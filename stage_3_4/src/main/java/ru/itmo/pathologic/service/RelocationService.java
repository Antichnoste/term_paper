package ru.itmo.pathologic.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.pathologic.config.security.AccessPolicy;
import ru.itmo.pathologic.dto.Commands;
import ru.itmo.pathologic.entity.*;
import ru.itmo.pathologic.repository.*;

@Service
@Transactional
@RequiredArgsConstructor
public class RelocationService {
    private final RelocationRepository relocations;
    private final ApplicationUserRepository users;
    private final DistrictRepository districts;
    private final QuarantineOrderRepository orders;
    private final CriticalOperations operations;
    private final AccessPolicy access;
    private final AuditLogRepository auditLog;

    public ApplicationUser permission(int id, Commands.Permission command) {
        access.require("coordinator");
        ApplicationUser user = users.lockById(id).orElseThrow(BusinessException::missing);
        if (command.allowed() && (command.reason() == null || command.reason().isBlank()))
            throw BusinessException.invalid("Нужно основание разрешения");
        if (command.districtId() != null && !command.districtId().equals(user.getDistrictId()))
            throw BusinessException.conflict("Житель сменил район. Обновите данные");
        if (command.allowed() && !orders.existsByDistrictIdAndStatus(user.getDistrictId(), "active"))
            throw BusinessException.conflict("В районе жителя нет карантина");
        user.setExitAllowed(command.allowed());
        user.setPermissionReason(command.allowed() ? command.reason() : null);
        user = users.saveAndFlush(user);
        auditLog.add(access.userId(), "app_user", "EXIT_PERMISSION", id);
        return user;
    }

    public Relocation create(Commands.Relocation command) {
        access.requireAssignee("coordinator");
        ApplicationUser user = users.lockById(command.residentId()).orElseThrow(BusinessException::missing);
        districts.findById(command.toDistrictId()).orElseThrow(BusinessException::missing);
        if (user.getDistrictId().equals(command.toDistrictId()))
            throw BusinessException.invalid("Нужен другой район назначения");
        Relocation value = new Relocation();
        value.setResidentId(user.getUserId());
        value.setFromDistrictId(user.getDistrictId());
        value.setToDistrictId(command.toDistrictId());
        value.setCoordinatorId(access.userId());
        value.setReason(command.reason());
        value.setStatus("planned");
        value = relocations.saveAndFlush(value);
        auditLog.add(access.userId(), "relocation", "INSERT", value.getRelocationId());
        return value;
    }

    public Relocation finish(int id) {
        access.require("coordinator");
        Relocation value = relocations.lockById(id).orElseThrow(BusinessException::missing);
        access.owner(value.getCoordinatorId());
        BusinessException.requireState(value.getStatus(), "planned");
        operations.completeRelocation(id);
        auditLog.add(access.userId(), "app_user", "RESET_PERMISSION", value.getResidentId());
        return relocations.findById(id).orElseThrow(BusinessException::missing);
    }

    public Relocation cancel(int id, Commands.Reason command) {
        access.require("coordinator");
        Relocation value = relocations.lockById(id).orElseThrow(BusinessException::missing);
        access.owner(value.getCoordinatorId());
        BusinessException.requireState(value.getStatus(), "planned");
        value.setStatus("cancelled");
        value.setResultReason(command.reason());
        value = relocations.saveAndFlush(value);
        auditLog.add(access.userId(), "relocation", "CANCEL", id);
        return value;
    }

    @Transactional(readOnly = true)
    public List<Relocation> relocations() {
        access.require("coordinator");
        return relocations.findAll(Sort.by("relocationId"));
    }
}

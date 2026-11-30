package ru.itmo.pathologic.service;

import ru.itmo.pathologic.entity.*;
import java.util.ArrayList;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;
import ru.itmo.pathologic.repository.*;
import ru.itmo.pathologic.entity.Relocation;
import ru.itmo.pathologic.dto.*;
import java.util.List;

/** Разрешения на выход и заявки на переселение; окончательные проверки выполняются в БД. */
@Service
@Transactional
@RequiredArgsConstructor
public class RelocationService {
    private final RelocationRepository relocations;
    private final ApplicationUserRepository users;
    private final DistrictRepository districts;
    private final AuditLogRepository logs;
    private final CriticalOperations operations;
    private final AccessPolicy access;
    private final PersistenceSupport store;

    /**
     * Разрешение относится к текущему району жителя и может существовать без заявки на переселение.
     */
    public Views.ApplicationUserView permission(int id, Commands.Permission command) {
        access.require("coordinator");
        ApplicationUser user = users.lockById(id).orElseThrow(BusinessException::missing);
        if (command.allowed() && (command.reason() == null || command.reason().isBlank()))
            throw BusinessException.invalid("Нужно основание разрешения");
        user.setExitAllowed(command.allowed());
        user.setPermissionReason(command.allowed() ? command.reason() : null);
        user = store.save(users, user);
        store.audit(logs, access.userId(), "app_user", "EXIT_PERMISSION", id);
        return Views.view(user);
    }

    /** Исходный район берется из профиля, чтобы клиент не подменил маршрут переселения. */
    public Views.RelocationView create(Commands.Relocation command) {
        access.require("coordinator");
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
        value = store.save(relocations, value);
        store.audit(logs, access.userId(), "relocation", "INSERT", value.getRelocationId());
        return Views.view(value);
    }

    /**
     * Проверки здоровья, безопасности района и допуска выполняет процедура; при отказе заявка
     * остается плановой.
     */
    public Views.RelocationView finish(int id) {
        access.require("coordinator");
        Relocation value = relocations.lockById(id).orElseThrow(BusinessException::missing);
        access.owner(value.getCoordinatorId());
        AccessPolicy.state(value.getStatus(), "planned");
        operations.completeRelocation(id);
        return Views.view(relocations.findById(id).orElseThrow(BusinessException::missing));
    }

    public Views.RelocationView cancel(int id, Commands.Reason command) {
        access.require("coordinator");
        Relocation value = relocations.lockById(id).orElseThrow(BusinessException::missing);
        access.owner(value.getCoordinatorId());
        AccessPolicy.state(value.getStatus(), "planned");
        value.setStatus("cancelled");
        value.setResultReason(command.reason());
        value = store.save(relocations, value);
        store.audit(logs, access.userId(), "relocation", "CANCEL", id);
        return Views.view(value);
    }

    @Transactional(readOnly = true)
    public List<Views.RelocationView> relocations() {
        access.require("coordinator");
        List<Views.RelocationView> result = new ArrayList<>();
        for (Relocation value : relocations.findAll(Sort.by("relocationId"))) {
            result.add(Views.view(value));
        }
        return result;
    }
}

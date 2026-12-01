package ru.itmo.pathologic.service;

import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.pathologic.config.security.AccessPolicy;
import ru.itmo.pathologic.dto.Commands;
import ru.itmo.pathologic.entity.*;
import ru.itmo.pathologic.repository.*;

@Service
@Transactional
@RequiredArgsConstructor
public class AccountService {
    private final ApplicationUserRepository users;
    private final DistrictRepository districts;
    private final PasswordEncoder passwords;
    private final AccessPolicy access;
    private final AuditLogRepository auditLog;

    public ApplicationUser register(Commands.Register command) {
        if (!districts.existsById(command.districtId())) throw BusinessException.missing();
        if (command.password().getBytes(StandardCharsets.UTF_8).length > 72)
            throw BusinessException.invalid("Пароль превышает 72 байта");
        if (users.findByLogin(command.login()).isPresent())
            throw BusinessException.conflict("Логин уже занят");
        ApplicationUser user = new ApplicationUser();
        user.setLogin(command.login());
        user.setName(command.name().strip());
        user.setPasswordHash(passwords.encode(command.password()));
        user.setRole("resident");
        user.setDistrictId(command.districtId());
        user.setExitAllowed(false);
        user = users.saveAndFlush(user);
        auditLog.add(user.getUserId(), "app_user", "REGISTER", user.getUserId());
        return user;
    }

    @Transactional(readOnly = true)
    public ApplicationUser profile() {
        return users.findById(access.userId()).orElseThrow(BusinessException::missing);
    }
}

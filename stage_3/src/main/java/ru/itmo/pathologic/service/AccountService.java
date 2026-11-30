package ru.itmo.pathologic.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import ru.itmo.pathologic.repository.*;
import ru.itmo.pathologic.entity.*;
import ru.itmo.pathologic.dto.*;
import java.nio.charset.StandardCharsets;

/** Регистрация жителя и чтение собственного профиля. Роль при регистрации назначает сервер. */
@Service
@Transactional
@RequiredArgsConstructor
public class AccountService {
    private final ApplicationUserRepository users;
    private final DistrictRepository districts;
    private final AuditLogRepository logs;
    private final PasswordEncoder passwords;
    private final AccessPolicy access;
    private final PersistenceSupport store;

    /** Клиент не может зарегистрировать сотрудника или назначить себе разрешение на выход. */
    public Views.ApplicationUserView register(Commands.Register command) {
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
        user = store.save(users, user);
        store.audit(logs, user.getUserId(), "app_user", "REGISTER", user.getUserId());
        return Views.view(user);
    }

    /** Профиль читается заново из БД: район и разрешение могли измениться после входа. */
    @Transactional(readOnly = true)
    public Views.ApplicationUserView profile() {
        return Views.view(users.findById(access.userId()).orElseThrow(BusinessException::missing));
    }
}

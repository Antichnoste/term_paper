package ru.itmo.pathologic.config;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.pathologic.entity.ApplicationUser;
import ru.itmo.pathologic.repository.ApplicationUserRepository;

/** Настраивает пароли пяти учебных аккаунтов из seed только при явно включенной инициализации. */
@Component
@ConditionalOnProperty(name = "app.demo-bootstrap", havingValue = "true")
public class DemoAccountInitializer implements ApplicationRunner {
    private final ApplicationUserRepository users;
    private final PasswordEncoder passwords;
    private final String password;

    public DemoAccountInitializer(
            ApplicationUserRepository users,
            PasswordEncoder passwords,
            @Value("${app.demo-password}") String password) {
        this.users = users;
        this.passwords = passwords;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (password.length() < 10 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Задайте корректный PATHOLOGIC_DEMO_PASSWORD");
        }
        String hash = passwords.encode(password);
        Map<String, String> roles = Map.of(
                "coordinator", "coordinator",
                "doctor", "doctor",
                "keeper", "storekeeper",
                "courier", "courier",
                "resident", "resident");
        for (Map.Entry<String, String> entry : roles.entrySet()) {
            ApplicationUser account = users.findByLogin(entry.getKey())
                    .orElseThrow(() -> new IllegalStateException("Сначала установите SQL второго этапа"));
            if (!entry.getValue().equals(account.getRole())) {
                throw new IllegalStateException("Неожиданная роль учебной учетной записи");
            }
            account.setPasswordHash(hash);
            users.save(account);
        }
        users.flush();
    }
}

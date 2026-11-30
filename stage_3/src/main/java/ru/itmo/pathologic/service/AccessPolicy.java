package ru.itmo.pathologic.service;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.context.SecurityContextHolder;
import ru.itmo.pathologic.config.UserPrincipal;

/** Общие проверки текущего пользователя, роли, владельца записи и допустимого состояния. */
@Component
public class AccessPolicy {
    /** Исполнитель берется из доверенного SecurityContext, а не из тела запроса. */
    public UserPrincipal actor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal p))
            throw new AuthenticationCredentialsNotFoundException("Нужен вход в систему");
        return p;
    }

    public int userId() {
        return actor().id();
    }

    public void require(String... roles) {
        String currentRole = actor().role();
        for (String role : roles) {
            if (role.equals(currentRole)) {
                return;
            }
        }
        throw new AccessDeniedException("Недостаточно прав");
    }

    /** Дополняет проверку роли ограничением доступа к конкретной записи. */
    public void owner(Integer owner) {
        if (!Integer.valueOf(userId()).equals(owner))
            throw new AccessDeniedException("Доступ к чужой записи запрещен");
    }

    public static void state(String actual, String expected) {
        if (!expected.equals(actual))
            throw BusinessException.conflict("Операция недоступна в текущем состоянии");
    }
}

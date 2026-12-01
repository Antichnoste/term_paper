package ru.itmo.pathologic.config.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class AccessPolicy {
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

    public void owner(Integer owner) {
        if (!Integer.valueOf(userId()).equals(owner))
            throw new AccessDeniedException("Доступ к чужой записи запрещен");
    }
}

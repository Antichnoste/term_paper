package ru.itmo.pathologic.config.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import ru.itmo.pathologic.repository.ApplicationUserRepository;

@Component
@RequiredArgsConstructor
public class AccessPolicy {
    private final ApplicationUserRepository users;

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

    // Назначение работы и смена роли блокируют одну и ту же запись.
    public void requireAssignee(String role) {
        require(role);
        UserPrincipal current = actor();
        users.lockById(current.id())
                .filter(u -> role.equals(u.getRole()) && u.getRoleVersion() == current.roleVersion())
                .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Роль изменилась"));
    }

    public void owner(Integer owner) {
        if (!Integer.valueOf(userId()).equals(owner))
            throw new AccessDeniedException("Доступ к чужой записи запрещен");
    }
}

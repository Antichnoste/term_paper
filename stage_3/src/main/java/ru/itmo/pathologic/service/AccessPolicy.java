package ru.itmo.pathologic.service;

import java.util.Arrays;
import org.springframework.stereotype.Component;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.context.SecurityContextHolder;
import ru.itmo.pathologic.config.UserPrincipal;

@Component
public class AccessPolicy {
    public UserPrincipal actor() {
        var authentication=SecurityContextHolder.getContext().getAuthentication();
        if(authentication==null || !(authentication.getPrincipal() instanceof UserPrincipal p))
            throw new AuthenticationCredentialsNotFoundException("Нужен вход в систему");
        return p;
    }
    public int userId() { return actor().id(); }
    public void require(String... roles) {
        if(Arrays.stream(roles).noneMatch(actor().role()::equals)) throw new AccessDeniedException("Недостаточно прав");
    }
    public void owner(Integer owner) {
        if(!Integer.valueOf(userId()).equals(owner)) throw new AccessDeniedException("Доступ к чужой записи запрещен");
    }
    public static void state(String actual,String expected) {
        if(!expected.equals(actual)) throw BusinessException.conflict("Операция недоступна в текущем состоянии");
    }
}

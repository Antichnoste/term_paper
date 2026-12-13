package ru.itmo.pathologic.config.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.keygen.KeyGenerators;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.util.WebUtils;
import ru.itmo.pathologic.dto.Commands;
import ru.itmo.pathologic.repository.ApplicationUserRepository;
import ru.itmo.pathologic.repository.RememberedLoginRepository;

@Service
@RequiredArgsConstructor
public class LoginService {
    private static final String REMEMBER = "PATHOLOGIC_REMEMBER";
    private static final Duration LIFETIME = Duration.ofDays(30);

    private final AuthenticationManager authenticationManager;
    private final ApplicationUserRepository users;
    private final RememberedLoginRepository remembered;
    private final CookieCsrfTokenRepository csrf;

    public record Session(int userId, int idleSeconds) {}

    public Session login(Commands.Login command, HttpServletRequest request, HttpServletResponse response) {
        if (command.password().getBytes(StandardCharsets.UTF_8).length > 72)
            throw new BadCredentialsException("Неверный логин или пароль");
        var credentials = UsernamePasswordAuthenticationToken.unauthenticated(command.login(), command.password());
        UserPrincipal user = (UserPrincipal) authenticationManager.authenticate(credentials).getPrincipal();
        logout(request, response);
        if (command.rememberMe()) {
            String token = HexFormat.of().formatHex(KeyGenerators.secureRandom(32).generateKey());
            remembered.save(hash(token), user, Instant.now().plus(LIFETIME));
            cookie(request, response, REMEMBER, token, (int) LIFETIME.toSeconds());
        } else {
            request.getSession().setAttribute("user",
                    new UserPrincipal(user.id(), user.login(), user.role(), user.roleVersion(), null));
        }
        return session(user, request);
    }

    public Session session(UserPrincipal user, HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return user == null ? null : new Session(user.id(), session == null ? 0 : session.getMaxInactiveInterval());
    }

    UserPrincipal currentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        UserPrincipal user;
        try {
            user = session == null ? null : (UserPrincipal) session.getAttribute("user");
        } catch (IllegalStateException expired) {
            return null;
        }
        if (user != null) {
            if (users.existsByUserIdAndRoleAndRoleVersion(user.id(), user.role(), user.roleVersion())) return user;
            invalidate(session);
            return null;
        }
        Cookie saved = WebUtils.getCookie(request, REMEMBER);
        return saved == null ? null : remembered.find(hash(saved.getValue())).orElse(null);
    }

    public void logout(HttpServletRequest request, HttpServletResponse response) {
        Cookie saved = WebUtils.getCookie(request, REMEMBER);
        if (saved != null) {
            remembered.revoke(hash(saved.getValue()));
            cookie(request, response, REMEMBER, "", 0);
        }
        invalidate(request.getSession(false));
        if (request.getRequestedSessionId() != null)
            cookie(request, response, "PATHOLOGIC_SESSION", "", 0);
        csrf.saveToken(csrf.generateToken(request), request, response);
    }

    private static void invalidate(HttpSession session) {
        if (session == null) return;
        try {
            session.invalidate();
        } catch (IllegalStateException expired) {
            // Параллельный запрос уже завершил этот сеанс.
        }
    }

    private static void cookie(HttpServletRequest request, HttpServletResponse response, String name, String value, int age) {
        Cookie cookie = new Cookie(name, value);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setSecure(request.isSecure());
        cookie.setAttribute("SameSite", "Lax");
        cookie.setMaxAge(age);
        response.addCookie(cookie);
    }

    private static byte[] hash(String token) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}

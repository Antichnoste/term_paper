package ru.itmo.pathologic.service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import ru.itmo.pathologic.config.UserPrincipal;
import ru.itmo.pathologic.dto.Commands;

@Service
@RequiredArgsConstructor
public class LoginService {
    private static final Duration TOKEN_LIFETIME = Duration.ofMinutes(5);

    private final AuthenticationManager authenticationManager;
    private final JwtEncoder jwtEncoder;

    public record Token(String accessToken, String tokenType, long expiresIn) {}

    public Token login(Commands.Login command) {
        if (command.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadCredentialsException("Неверный логин или пароль");
        }
        // Spring Security сверяет пароль с хешем BCrypt из БД.
        Authentication credentials = UsernamePasswordAuthenticationToken.unauthenticated(
                command.login(), command.password());
        Authentication authenticated = authenticationManager.authenticate(credentials);
        UserPrincipal user = (UserPrincipal) authenticated.getPrincipal();

        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(Integer.toString(user.id()))
                .claim("login", user.login())
                .claim("role", user.role())
                .issuedAt(now)
                .expiresAt(now.plus(TOKEN_LIFETIME))
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String jwt = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new Token(jwt, "Bearer", TOKEN_LIFETIME.toSeconds());
    }
}

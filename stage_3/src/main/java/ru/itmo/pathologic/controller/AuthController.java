package ru.itmo.pathologic.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import ru.itmo.pathologic.service.AccountService;
import ru.itmo.pathologic.dto.*;

@RestController
public class AuthController {
    private final AccountService accounts;
    public AuthController(AccountService accounts) { this.accounts=accounts; }
    public record Token(String token,String headerName,String parameterName) {}
    @GetMapping("/api/auth/csrf") public Token csrf(CsrfToken token) { return new Token(token.getToken(),token.getHeaderName(),token.getParameterName()); }
    @PostMapping("/api/auth/register") @ResponseStatus(HttpStatus.CREATED)
    public Views.ApplicationUserView register(@Valid @RequestBody Commands.Register command) { return accounts.register(command); }
    @GetMapping("/api/me") public Views.ApplicationUserView profile() { return accounts.profile(); }
    // Login and logout are handled by the Spring Security filter chain.
}

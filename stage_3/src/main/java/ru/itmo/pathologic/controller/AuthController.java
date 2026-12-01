package ru.itmo.pathologic.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.itmo.pathologic.config.security.LoginService;
import ru.itmo.pathologic.dto.Commands;
import ru.itmo.pathologic.entity.ApplicationUser;
import ru.itmo.pathologic.service.AccountService;

@RestController
@RequiredArgsConstructor
@Tag(name = "Вход и профиль")
public class AuthController {
    private final AccountService accounts;
    private final LoginService loginService;

    @PostMapping("/api/auth/login")
    @Operation(summary = "Войти и получить JWT на пять минут")
    @SecurityRequirements
    public ResponseEntity<LoginService.Token> login(@Valid @RequestBody Commands.Login command) {
        LoginService.Token token = loginService.login(command);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(token);
    }

    @PostMapping("/api/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Зарегистрировать жителя")
    @SecurityRequirements
    public ApplicationUser register(@Valid @RequestBody Commands.Register command) {
        return accounts.register(command);
    }

    @GetMapping("/api/me")
    @Operation(summary = "Посмотреть свой профиль и роль")
    public ApplicationUser profile() {
        return accounts.profile();
    }
}

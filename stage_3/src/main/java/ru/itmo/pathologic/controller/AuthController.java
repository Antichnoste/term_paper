package ru.itmo.pathologic.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.itmo.pathologic.config.security.LoginService;
import ru.itmo.pathologic.config.security.UserPrincipal;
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
    @Operation(summary = "Войти на 30 минут бездействия или запомнить браузер на 30 дней")
    @SecurityRequirements
    public LoginService.Session login(@Valid @RequestBody Commands.Login command, HttpServletRequest request,
                                      HttpServletResponse response) {
        return loginService.login(command, request, response);
    }

    @GetMapping("/api/auth/session")
    @Operation(summary = "Проверить текущий сеанс")
    @SecurityRequirements
    public LoginService.Session session(@AuthenticationPrincipal UserPrincipal user, HttpServletRequest request) {
        return loginService.session(user, request);
    }

    @PostMapping("/api/auth/logout")
    @Operation(summary = "Выйти на этом устройстве")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        loginService.logout(request, response);
    }

    @PostMapping("/api/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Зарегистрировать жителя")
    @SecurityRequirements
    public ApplicationUser register(@Valid @RequestBody Commands.Register command) {
        return accounts.register(command);
    }

    @PutMapping("/api/users/{id}/role")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Назначить или снять служебную роль")
    public void changeRole(@PathVariable int id, @Valid @RequestBody Commands.Role command) {
        accounts.changeRole(id, command.role());
    }

    @GetMapping("/api/me")
    @Operation(summary = "Посмотреть свой профиль и роль")
    public ApplicationUser profile() {
        return accounts.profile();
    }
}

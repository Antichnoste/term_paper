package ru.itmo.pathologic.controller;

import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.FieldError;
import org.springframework.dao.DataAccessException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import ru.itmo.pathologic.service.BusinessException;

/** Преобразование исключений в HTTP-ответы без раскрытия SQL, паролей и стека клиенту. */
@RestControllerAdvice
@Slf4j
public class ApiExceptionHandler {

    public record Error(String message, Map<String, String> fields) {}

    @ExceptionHandler(BusinessException.class)
    ResponseEntity<Error> business(BusinessException e) {
        return ResponseEntity.status(e.getStatus()).body(new Error(e.getMessage(), Map.of()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<Error> forbidden(AccessDeniedException e) {
        return ResponseEntity.status(403).body(new Error("Недостаточно прав", Map.of()));
    }

    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<Error> unauthorized(AuthenticationException e) {
        String message = "Нужен вход в систему";
        if (e instanceof BadCredentialsException) {
            message = "Неверный логин или пароль";
        }
        return ResponseEntity.status(401).body(new Error(message, Map.of()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Error> validation(MethodArgumentNotValidException e) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (FieldError error : e.getBindingResult().getFieldErrors()) {
            fields.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return ResponseEntity.badRequest().body(new Error("Проверьте поля запроса", fields));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Error> json(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest()
                .body(new Error("Неверный формат JSON или неизвестное поле", Map.of()));
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<Error> database(DataAccessException e) {
        log.warn("Операция отклонена базой данных", e);
        return ResponseEntity.status(409)
                .body(
                        new Error(
                                "Операция нарушает правила целостности или уже выполнена",
                                Map.of()));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Error> unexpected(Exception e) {
        log.error("Непредвиденная ошибка запроса", e);
        return ResponseEntity.internalServerError()
                .body(new Error("Внутренняя ошибка. Подробности записаны в журнал", Map.of()));
    }
}

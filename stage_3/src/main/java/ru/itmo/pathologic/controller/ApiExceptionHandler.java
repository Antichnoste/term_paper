package ru.itmo.pathologic.controller;

import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import ru.itmo.pathologic.service.BusinessException;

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
        Throwable root = NestedExceptionUtils.getMostSpecificCause(e);
        if (!(root instanceof PSQLException pg) || pg.getServerErrorMessage() == null)
            return unavailable(e);
        ServerErrorMessage detail = pg.getServerErrorMessage();
        String message = switch (pg.getSQLState()) {
            case "P0001" -> switch (detail.getMessage()) {
                case "Недостаточно ресурса", "Груз не соответствует заявке",
                     "Все партии должны быть учтены и проверены", "Количество партий превышает полученный груз",
                     "Нужна актуальная рекомендация врача", "Нужно разрешение на выход из карантина",
                     "Исходный район уже изменился", "Нет ресурсов для приемки",
                     "Последний осмотр не подтверждает здоровье или район назначения небезопасен" ->
                        detail.getMessage();
                default -> "Операция недоступна в текущем состоянии. Обновите данные.";
            };
            case "23505" -> switch (String.valueOf(detail.getConstraint())) {
                case "pathologic_one_doctor_slot" -> "У врача уже есть приём на это время";
                case "pathologic_one_patient_slot" -> "Пациент уже записан на это время";
                case "pathologic_one_relocation" -> "У жителя уже запланировано переселение";
                case "pathologic_one_active_order" -> "В районе уже действует приказ";
                case "pathologic_meat_batch_batch_number_key" -> "Такой номер партии уже существует";
                case "pathologic_order_version_assessment_id_key" -> "Для новой версии нужна новая оценка врача";
                case "pathologic_experiment_sample_id_key" -> "Образец уже использован";
                case "pathologic_app_user_login_key" -> "Логин уже занят";
                default -> "Запись уже существует. Обновите данные.";
            };
            case "P0002", "23503", "23514", "40001", "40P01" -> "Проверьте состояние записи и повторите операцию.";
            default -> null;
        };
        if (message == null) return unavailable(e);
        return ResponseEntity.status(409).body(new Error(message, Map.of()));
    }

    @ExceptionHandler(CannotCreateTransactionException.class)
    ResponseEntity<Error> unavailable(Exception e) {
        log.error("Не удалось выполнить операцию в БД", e);
        return ResponseEntity.status(503).body(new Error("Сервис временно недоступен", Map.of()));
    }
}

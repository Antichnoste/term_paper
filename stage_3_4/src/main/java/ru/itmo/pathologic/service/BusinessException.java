package ru.itmo.pathologic.service;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class BusinessException extends RuntimeException {
    private final HttpStatus status;

    public BusinessException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public static BusinessException conflict(String message) {
        return new BusinessException(HttpStatus.CONFLICT, message);
    }

    public static BusinessException invalid(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }

    public static BusinessException missing() {
        return new BusinessException(HttpStatus.NOT_FOUND, "Запись не найдена");
    }

    public static void requireState(String actual, String expected) {
        if (!expected.equals(actual))
            throw conflict("Операция недоступна в текущем состоянии");
    }
}

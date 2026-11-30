package ru.itmo.pathologic;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Точка входа Spring Boot. Конфигурация слоев и репозиториев находится в подпакетах. */
@SpringBootApplication
public class PathologicApplication {
    public static void main(String[] args) {
        SpringApplication.run(PathologicApplication.class, args);
    }
}

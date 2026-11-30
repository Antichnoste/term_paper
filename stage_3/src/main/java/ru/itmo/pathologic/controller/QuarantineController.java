package ru.itmo.pathologic.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.itmo.pathologic.service.QuarantineService;
import ru.itmo.pathologic.dto.*;
import java.util.List;

/**
 * REST-маршруты: оценки района и версии карантинных приказов. Правила операций находятся в сервисе.
 */
@RestController
@Tag(name = "Карантин")
@RequestMapping("/api/quarantine")
@RequiredArgsConstructor
public class QuarantineController {
    private final QuarantineService quarantine;

    @GetMapping("/assessments")
    @Operation(summary = "Список оценок районов")
    public List<Views.AssessmentView> assessments() {
        return quarantine.assessments();
    }

    @PostMapping("/assessments")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Оценить состояние района")
    public Views.AssessmentView assess(@Valid @RequestBody Commands.Assessment command) {
        return quarantine.assess(command);
    }

    @GetMapping("/orders")
    @Operation(summary = "Список приказов о карантине")
    public List<Views.QuarantineOrderView> orders() {
        return quarantine.orders();
    }

    @GetMapping("/orders/{id}/versions")
    @Operation(summary = "История версий приказа")
    public List<Views.OrderVersionView> versions(@PathVariable int id) {
        return quarantine.versions(id);
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать, изменить или закрыть приказ")
    public Views.OrderVersionView change(@Valid @RequestBody Commands.Quarantine command) {
        return quarantine.change(command);
    }
}

package ru.itmo.pathologic.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.itmo.pathologic.dto.Commands;
import ru.itmo.pathologic.entity.Assessment;
import ru.itmo.pathologic.entity.OrderVersion;
import ru.itmo.pathologic.entity.QuarantineOrder;
import ru.itmo.pathologic.service.QuarantineService;

@RestController
@Tag(name = "Карантин")
@RequestMapping("/api/quarantine")
@RequiredArgsConstructor
public class QuarantineController {
    private final QuarantineService quarantine;

    @GetMapping("/assessments")
    @Operation(summary = "Список оценок районов")
    public List<Assessment> assessments() {
        return quarantine.assessments();
    }

    @PostMapping("/assessments")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Оценить состояние района")
    public Assessment assess(@Valid @RequestBody Commands.Assessment command) {
        return quarantine.assess(command);
    }

    @GetMapping("/orders")
    @Operation(summary = "Список приказов о карантине")
    public List<QuarantineOrder> orders() {
        return quarantine.orders();
    }

    @GetMapping("/orders/{id}/versions")
    @Operation(summary = "История версий приказа")
    public List<OrderVersion> versions(@PathVariable int id) {
        return quarantine.versions(id);
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать, изменить или закрыть приказ")
    public OrderVersion change(@Valid @RequestBody Commands.Quarantine command) {
        return quarantine.change(command);
    }
}

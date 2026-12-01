package ru.itmo.pathologic.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.itmo.pathologic.dto.Commands;
import ru.itmo.pathologic.entity.ApplicationUser;
import ru.itmo.pathologic.entity.Relocation;
import ru.itmo.pathologic.service.RelocationService;

@RestController
@Tag(name = "Переселение")
@RequestMapping("/api")
@RequiredArgsConstructor
public class RelocationController {
    private final RelocationService relocations;

    @PutMapping("/residents/{id}/exit-permission")
    @Operation(summary = "Установить разрешение на выход")
    public ApplicationUser permission(
            @PathVariable int id, @Valid @RequestBody Commands.Permission command) {
        return relocations.permission(id, command);
    }

    @GetMapping("/relocations")
    @Operation(summary = "Список переселений")
    public List<Relocation> list() {
        return relocations.relocations();
    }

    @PostMapping("/relocations")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Назначить переселение")
    public Relocation create(@Valid @RequestBody Commands.Relocation command) {
        return relocations.create(command);
    }

    @PostMapping("/relocations/{id}/complete")
    @Operation(summary = "Завершить переселение")
    public Relocation finish(@PathVariable int id) {
        return relocations.finish(id);
    }

    @PostMapping("/relocations/{id}/cancel")
    @Operation(summary = "Отменить переселение")
    public Relocation cancel(
            @PathVariable int id, @Valid @RequestBody Commands.Reason command) {
        return relocations.cancel(id, command);
    }
}

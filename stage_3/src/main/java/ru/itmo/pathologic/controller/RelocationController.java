package ru.itmo.pathologic.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.itmo.pathologic.service.RelocationService;
import ru.itmo.pathologic.dto.*;
import java.util.List;

/** REST-маршруты: индивидуальные разрешения и переселения. Правила операций находятся в сервисе. */
@RestController
@Tag(name = "Переселение")
@RequestMapping("/api")
@RequiredArgsConstructor
public class RelocationController {
    private final RelocationService relocations;

    @PutMapping("/residents/{id}/exit-permission")
    @Operation(summary = "Установить разрешение на выход")
    public Views.ApplicationUserView permission(
            @PathVariable int id, @Valid @RequestBody Commands.Permission command) {
        return relocations.permission(id, command);
    }

    @GetMapping("/relocations")
    @Operation(summary = "Список переселений")
    public List<Views.RelocationView> list() {
        return relocations.relocations();
    }

    @PostMapping("/relocations")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Назначить переселение")
    public Views.RelocationView create(@Valid @RequestBody Commands.Relocation command) {
        return relocations.create(command);
    }

    @PostMapping("/relocations/{id}/complete")
    @Operation(summary = "Завершить переселение")
    public Views.RelocationView finish(@PathVariable int id) {
        return relocations.finish(id);
    }

    @PostMapping("/relocations/{id}/cancel")
    @Operation(summary = "Отменить переселение")
    public Views.RelocationView cancel(
            @PathVariable int id, @Valid @RequestBody Commands.Reason command) {
        return relocations.cancel(id, command);
    }
}

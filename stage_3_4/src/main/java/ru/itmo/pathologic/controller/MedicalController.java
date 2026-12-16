package ru.itmo.pathologic.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.itmo.pathologic.dto.Commands;
import ru.itmo.pathologic.entity.MedicalVisit;
import ru.itmo.pathologic.entity.Notification;
import ru.itmo.pathologic.service.MedicalService;

@RestController
@Tag(name = "Приёмы и уведомления")
@RequestMapping("/api")
@RequiredArgsConstructor
public class MedicalController {
    private final MedicalService medical;

    @GetMapping("/me/visits")
    @Operation(summary = "Мои приёмы")
    public List<MedicalVisit> mine() {
        return medical.myVisits();
    }

    @GetMapping("/me/notifications")
    @Operation(summary = "Мои уведомления")
    public List<Notification> notifications() {
        return medical.notifications();
    }

    @PostMapping("/me/notifications/{id}/read")
    @Operation(summary = "Отметить уведомление прочитанным")
    public Notification read(@PathVariable int id) {
        return medical.readNotification(id);
    }

    @GetMapping("/medical/visits")
    @Operation(summary = "Назначенные врачу приёмы")
    public List<MedicalVisit> assigned() {
        return medical.doctorVisits();
    }

    @GetMapping("/medical/visits/{id}")
    @Operation(summary = "Посмотреть запись о приёме")
    public MedicalVisit visit(@PathVariable int id) {
        return medical.visit(id);
    }

    @PostMapping("/medical/visits")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Назначить приём")
    public MedicalVisit schedule(@Valid @RequestBody Commands.Visit command) {
        return medical.schedule(command);
    }

    @PatchMapping("/medical/visits/{id}")
    @Operation(summary = "Перенести приём")
    public MedicalVisit reschedule(
            @PathVariable int id, @Valid @RequestBody Commands.Reschedule command) {
        return medical.reschedule(id, command);
    }

    @PostMapping("/medical/visits/{id}/cancel")
    @Operation(summary = "Отменить приём")
    public MedicalVisit cancel(@PathVariable int id) {
        return medical.cancel(id);
    }

    @PostMapping("/medical/visits/{id}/complete")
    @Operation(summary = "Записать результат приёма")
    public MedicalVisit examine(
            @PathVariable int id, @Valid @RequestBody Commands.Examination command) {
        return medical.examine(id, command);
    }
}

package ru.itmo.pathologic.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.itmo.pathologic.service.MedicalService;
import ru.itmo.pathologic.dto.*;
import java.util.List;

@RestController
@RequestMapping("/api")
public class MedicalController {
    private final MedicalService medical;
    public MedicalController(MedicalService medical) { this.medical=medical; }
    @GetMapping("/me/visits") public List<Views.MedicalVisitView> mine() { return medical.myVisits(); }
    @GetMapping("/me/notifications") public List<Views.NotificationView> notifications() { return medical.notifications(); }
    @PostMapping("/me/notifications/{id}/read") public Views.NotificationView read(@PathVariable int id) { return medical.readNotification(id); }
    @GetMapping("/medical/visits") public List<Views.MedicalVisitView> assigned() { return medical.doctorVisits(); }
    @GetMapping("/medical/visits/{id}") public Views.MedicalVisitView visit(@PathVariable int id) { return medical.visit(id); }
    @PostMapping("/medical/visits") @ResponseStatus(HttpStatus.CREATED)
    public Views.MedicalVisitView schedule(@Valid @RequestBody Commands.Visit command) { return medical.schedule(command); }
    @PatchMapping("/medical/visits/{id}") public Views.MedicalVisitView reschedule(@PathVariable int id,@Valid @RequestBody Commands.Reschedule command) { return medical.reschedule(id,command); }
    @PostMapping("/medical/visits/{id}/cancel") public Views.MedicalVisitView cancel(@PathVariable int id) { return medical.cancel(id); }
    @PostMapping("/medical/visits/{id}/complete") public Views.MedicalVisitView examine(@PathVariable int id,@Valid @RequestBody Commands.Examination command) { return medical.examine(id,command); }
}

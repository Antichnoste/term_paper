package ru.itmo.pathologic.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.itmo.pathologic.service.QuarantineService;
import ru.itmo.pathologic.dto.*;
import java.util.List;

@RestController
@RequestMapping("/api/quarantine")
public class QuarantineController {
    private final QuarantineService quarantine;
    public QuarantineController(QuarantineService quarantine) { this.quarantine=quarantine; }
    @GetMapping("/assessments") public List<Views.AssessmentView> assessments() { return quarantine.assessments(); }
    @PostMapping("/assessments") @ResponseStatus(HttpStatus.CREATED)
    public Views.AssessmentView assess(@Valid @RequestBody Commands.Assessment command) { return quarantine.assess(command); }
    @GetMapping("/orders") public List<Views.QuarantineOrderView> orders() { return quarantine.orders(); }
    @GetMapping("/orders/{id}/versions") public List<Views.OrderVersionView> versions(@PathVariable int id) { return quarantine.versions(id); }
    @PostMapping("/orders") @ResponseStatus(HttpStatus.CREATED)
    public Views.OrderVersionView change(@Valid @RequestBody Commands.Quarantine command) { return quarantine.change(command); }
}

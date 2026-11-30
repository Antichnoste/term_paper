package ru.itmo.pathologic.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.itmo.pathologic.service.RelocationService;
import ru.itmo.pathologic.dto.*;
import java.util.List;

@RestController
@RequestMapping("/api")
public class RelocationController {
    private final RelocationService relocations;
    public RelocationController(RelocationService relocations) { this.relocations=relocations; }
    @PutMapping("/residents/{id}/exit-permission") public Views.ApplicationUserView permission(@PathVariable int id,@Valid @RequestBody Commands.Permission command) { return relocations.permission(id,command); }
    @GetMapping("/relocations") public List<Views.RelocationView> list() { return relocations.relocations(); }
    @PostMapping("/relocations") @ResponseStatus(HttpStatus.CREATED)
    public Views.RelocationView create(@Valid @RequestBody Commands.Relocation command) { return relocations.create(command); }
    @PostMapping("/relocations/{id}/complete") public Views.RelocationView finish(@PathVariable int id) { return relocations.finish(id); }
    @PostMapping("/relocations/{id}/cancel") public Views.RelocationView cancel(@PathVariable int id,@Valid @RequestBody Commands.Reason command) { return relocations.cancel(id,command); }
}

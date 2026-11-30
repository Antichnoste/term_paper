package ru.itmo.pathologic.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.itmo.pathologic.service.ResearchService;
import ru.itmo.pathologic.dto.*;
import java.util.List;

@RestController
@RequestMapping("/api")
public class ResearchController {
    private final ResearchService research;
    public ResearchController(ResearchService research) { this.research=research; }
    @GetMapping("/expeditions") public List<Views.ExpeditionView> expeditions() { return research.expeditions(); }
    @PostMapping("/expeditions") @ResponseStatus(HttpStatus.CREATED)
    public Views.ExpeditionView create(@Valid @RequestBody Commands.Expedition command) { return research.create(command); }
    @PostMapping("/expeditions/{id}/start") public Views.ExpeditionView start(@PathVariable int id) { return research.transition(id,"in_progress"); }
    @PostMapping("/expeditions/{id}/cancel") public Views.ExpeditionView cancel(@PathVariable int id) { return research.transition(id,"cancelled"); }
    @PostMapping("/expeditions/{id}/complete") public Views.ExpeditionView finish(@PathVariable int id,@Valid @RequestBody Commands.ExpeditionResult command) { return research.finish(id,command); }
    @GetMapping("/expeditions/{id}/samples") public List<Views.SampleView> samples(@PathVariable int id) { return research.samples(id); }
    @GetMapping("/experiments") public List<Views.ExperimentView> experiments() { return research.experiments(); }
    @PostMapping("/experiments") @ResponseStatus(HttpStatus.CREATED)
    public Views.ExperimentView experiment(@Valid @RequestBody Commands.Experiment command) { return research.experiment(command); }
    @PostMapping("/experiments/{id}/complete") public Views.ExperimentView result(@PathVariable int id,@Valid @RequestBody Commands.ExperimentResult command) { return research.finishExperiment(id,command); }
}

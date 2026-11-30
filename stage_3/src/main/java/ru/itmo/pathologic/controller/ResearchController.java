package ru.itmo.pathologic.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.itmo.pathologic.service.ResearchService;
import ru.itmo.pathologic.dto.*;
import java.util.List;

/** REST-маршруты: экспедиции, образцы и эксперименты. Правила операций находятся в сервисе. */
@RestController
@Tag(name = "Экспедиции и эксперименты")
@RequestMapping("/api")
@RequiredArgsConstructor
public class ResearchController {
    private final ResearchService research;

    @GetMapping("/expeditions")
    @Operation(summary = "Список экспедиций")
    public List<Views.ExpeditionView> expeditions() {
        return research.expeditions();
    }

    @PostMapping("/expeditions")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Запланировать экспедицию")
    public Views.ExpeditionView create(@Valid @RequestBody Commands.Expedition command) {
        return research.create(command);
    }

    @PostMapping("/expeditions/{id}/start")
    @Operation(summary = "Начать экспедицию")
    public Views.ExpeditionView start(@PathVariable int id) {
        return research.transition(id, "in_progress");
    }

    @PostMapping("/expeditions/{id}/cancel")
    @Operation(summary = "Отменить экспедицию")
    public Views.ExpeditionView cancel(@PathVariable int id) {
        return research.transition(id, "cancelled");
    }

    @PostMapping("/expeditions/{id}/complete")
    @Operation(summary = "Завершить экспедицию")
    public Views.ExpeditionView finish(
            @PathVariable int id, @Valid @RequestBody Commands.ExpeditionResult command) {
        return research.finish(id, command);
    }

    @GetMapping("/expeditions/{id}/samples")
    @Operation(summary = "Образцы экспедиции")
    public List<Views.SampleView> samples(@PathVariable int id) {
        return research.samples(id);
    }

    @GetMapping("/experiments")
    @Operation(summary = "Список экспериментов")
    public List<Views.ExperimentView> experiments() {
        return research.experiments();
    }

    @PostMapping("/experiments")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать эксперимент")
    public Views.ExperimentView experiment(@Valid @RequestBody Commands.Experiment command) {
        return research.experiment(command);
    }

    @PostMapping("/experiments/{id}/complete")
    @Operation(summary = "Записать результат эксперимента")
    public Views.ExperimentView result(
            @PathVariable int id, @Valid @RequestBody Commands.ExperimentResult command) {
        return research.finishExperiment(id, command);
    }
}

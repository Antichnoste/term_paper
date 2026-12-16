package ru.itmo.pathologic.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.itmo.pathologic.dto.Commands;
import ru.itmo.pathologic.entity.Expedition;
import ru.itmo.pathologic.entity.Experiment;
import ru.itmo.pathologic.entity.Sample;
import ru.itmo.pathologic.service.ResearchService;

@RestController
@Tag(name = "Экспедиции и эксперименты")
@RequestMapping("/api")
@RequiredArgsConstructor
public class ResearchController {
    private final ResearchService research;

    @GetMapping("/expeditions")
    @Operation(summary = "Список экспедиций")
    public List<Expedition> expeditions() {
        return research.expeditions();
    }

    @PostMapping("/expeditions/request")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Запросить экспедицию в район")
    public Expedition request(@Valid @RequestBody Commands.ExpeditionRequest command) {
        return research.request(command);
    }

    @PostMapping("/expeditions/{id}/plan")
    @Operation(summary = "Назначить ответственного по запросу врача")
    public Expedition plan(@PathVariable int id, @Valid @RequestBody Commands.Assignment command) {
        return research.review(id, command.responsibleId());
    }

    @PostMapping("/expeditions/{id}/reject")
    @Operation(summary = "Отклонить запрос врача")
    public Expedition reject(@PathVariable int id) {
        return research.review(id, null);
    }

    @PostMapping("/expeditions")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Запланировать экспедицию")
    public Expedition create(@Valid @RequestBody Commands.Expedition command) {
        return research.create(command);
    }

    @PostMapping("/expeditions/{id}/start")
    @Operation(summary = "Начать экспедицию")
    public Expedition start(@PathVariable int id) {
        return research.transition(id, "in_progress");
    }

    @PostMapping("/expeditions/{id}/cancel")
    @Operation(summary = "Отменить экспедицию")
    public Expedition cancel(@PathVariable int id) {
        return research.transition(id, "cancelled");
    }

    @PostMapping("/expeditions/{id}/complete")
    @Operation(summary = "Завершить экспедицию")
    public Expedition finish(
            @PathVariable int id, @Valid @RequestBody Commands.ExpeditionResult command) {
        return research.finish(id, command);
    }

    @GetMapping("/expeditions/{id}/samples")
    @Operation(summary = "Образцы экспедиции")
    public List<Sample> samples(@PathVariable int id) {
        return research.samples(id);
    }

    @GetMapping("/experiments")
    @Operation(summary = "Список экспериментов")
    public List<Experiment> experiments() {
        return research.experiments();
    }

    @PostMapping("/experiments")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать эксперимент")
    public Experiment experiment(@Valid @RequestBody Commands.Experiment command) {
        return research.experiment(command);
    }

    @PostMapping("/experiments/{id}/complete")
    @Operation(summary = "Записать результат эксперимента")
    public Experiment result(
            @PathVariable int id, @Valid @RequestBody Commands.ExperimentResult command) {
        return research.finishExperiment(id, command);
    }
}

package ru.itmo.pathologic.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.itmo.pathologic.dto.Commands;
import ru.itmo.pathologic.entity.CourierTrip;
import ru.itmo.pathologic.entity.TripItem;
import ru.itmo.pathologic.service.TripService;

@RestController
@Tag(name = "Курьерские рейсы")
@RequestMapping("/api/trips")
@RequiredArgsConstructor
public class TripController {
    private final TripService trips;

    @GetMapping
    @Operation(summary = "Список рейсов")
    public List<CourierTrip> list() {
        return trips.trips();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Посмотреть рейс")
    public CourierTrip trip(@PathVariable int id) {
        return trips.trip(id);
    }

    @GetMapping("/{id}/items")
    @Operation(summary = "Посмотреть груз рейса")
    public List<TripItem> items(@PathVariable int id) {
        return trips.items(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Назначить рейс")
    public CourierTrip create(@Valid @RequestBody Commands.Trip command) {
        return trips.create(command);
    }

    @PutMapping("/{id}/items")
    @Operation(summary = "Изменить груз доставки")
    public List<TripItem> cargo(
            @PathVariable int id, @Valid @RequestBody Commands.Cargo command) {
        return trips.cargo(id, command);
    }

    @PostMapping("/{id}/accept")
    @Operation(summary = "Принять рейс")
    public CourierTrip accept(@PathVariable int id) {
        return trips.accept(id);
    }

    @PostMapping("/{id}/depart")
    @Operation(summary = "Отправиться к станции или бойне")
    public CourierTrip depart(@PathVariable int id) {
        return trips.depart(id);
    }

    @PostMapping("/{id}/dispatch")
    @Operation(summary = "Выдать груз для доставки в район")
    public CourierTrip dispatch(@PathVariable int id) {
        return trips.dispatch(id);
    }

    @PostMapping("/{id}/finish")
    @Operation(summary = "Завершить рейс")
    public CourierTrip finish(
            @PathVariable int id, @Valid @RequestBody Commands.FinishTrip command) {
        return trips.finish(id, command);
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Отменить рейс")
    public CourierTrip cancel(
            @PathVariable int id, @Valid @RequestBody Commands.Reason command) {
        return trips.cancel(id, command);
    }

    @PostMapping("/{id}/lost")
    @Operation(summary = "Отметить потерю рейса")
    public CourierTrip lost(
            @PathVariable int id, @Valid @RequestBody Commands.Reason command) {
        return trips.lose(id, command);
    }
}

package ru.itmo.pathologic.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.itmo.pathologic.service.TripService;
import ru.itmo.pathologic.dto.*;
import java.util.List;

/**
 * REST-маршруты: рейсы курьера, груз и переходы состояния. Правила операций находятся в сервисе.
 */
@RestController
@Tag(name = "Курьерские рейсы")
@RequestMapping("/api/trips")
@RequiredArgsConstructor
public class TripController {
    private final TripService trips;

    @GetMapping
    @Operation(summary = "Список рейсов")
    public List<Views.CourierTripView> list() {
        return trips.trips();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Посмотреть рейс")
    public Views.CourierTripView trip(@PathVariable int id) {
        return trips.trip(id);
    }

    @GetMapping("/{id}/items")
    @Operation(summary = "Посмотреть груз рейса")
    public List<Views.TripItemView> items(@PathVariable int id) {
        return trips.items(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Назначить рейс")
    public Views.CourierTripView create(@Valid @RequestBody Commands.Trip command) {
        return trips.create(command);
    }

    @PutMapping("/{id}/items")
    @Operation(summary = "Изменить груз доставки")
    public List<Views.TripItemView> cargo(
            @PathVariable int id, @Valid @RequestBody Commands.Cargo command) {
        return trips.cargo(id, command);
    }

    @PostMapping("/{id}/accept")
    @Operation(summary = "Принять рейс")
    public Views.CourierTripView accept(@PathVariable int id) {
        return trips.accept(id);
    }

    @PostMapping("/{id}/depart")
    @Operation(summary = "Отправиться к станции или бойне")
    public Views.CourierTripView depart(@PathVariable int id) {
        return trips.depart(id);
    }

    @PostMapping("/{id}/dispatch")
    @Operation(summary = "Выдать груз для доставки в район")
    public Views.CourierTripView dispatch(@PathVariable int id) {
        return trips.dispatch(id);
    }

    @PostMapping("/{id}/finish")
    @Operation(summary = "Завершить рейс")
    public Views.CourierTripView finish(
            @PathVariable int id, @Valid @RequestBody Commands.FinishTrip command) {
        return trips.finish(id, command);
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Отменить рейс")
    public Views.CourierTripView cancel(
            @PathVariable int id, @Valid @RequestBody Commands.Reason command) {
        return trips.cancel(id, command);
    }

    @PostMapping("/{id}/lost")
    @Operation(summary = "Отметить потерю рейса")
    public Views.CourierTripView lost(
            @PathVariable int id, @Valid @RequestBody Commands.Reason command) {
        return trips.lose(id, command);
    }
}

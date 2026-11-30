package ru.itmo.pathologic.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.itmo.pathologic.service.TripService;
import ru.itmo.pathologic.dto.*;
import java.util.List;

@RestController
@RequestMapping("/api/trips")
public class TripController {
    private final TripService trips;
    public TripController(TripService trips) { this.trips=trips; }
    @GetMapping public List<Views.CourierTripView> list() { return trips.trips(); }
    @GetMapping("/{id}") public Views.CourierTripView trip(@PathVariable int id) { return trips.trip(id); }
    @GetMapping("/{id}/items") public List<Views.TripItemView> items(@PathVariable int id) { return trips.items(id); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public Views.CourierTripView create(@Valid @RequestBody Commands.Trip command) { return trips.create(command); }
    @PutMapping("/{id}/items") public List<Views.TripItemView> cargo(@PathVariable int id,@Valid @RequestBody Commands.Cargo command) { return trips.cargo(id,command); }
    @PostMapping("/{id}/accept") public Views.CourierTripView accept(@PathVariable int id) { return trips.accept(id); }
    @PostMapping("/{id}/depart") public Views.CourierTripView depart(@PathVariable int id) { return trips.depart(id); }
    @PostMapping("/{id}/dispatch") public Views.CourierTripView dispatch(@PathVariable int id) { return trips.dispatch(id); }
    @PostMapping("/{id}/finish") public Views.CourierTripView finish(@PathVariable int id,@Valid @RequestBody Commands.FinishTrip command) { return trips.finish(id,command); }
    @PostMapping("/{id}/cancel") public Views.CourierTripView cancel(@PathVariable int id,@Valid @RequestBody Commands.Reason command) { return trips.cancel(id,command); }
    @PostMapping("/{id}/lost") public Views.CourierTripView lost(@PathVariable int id,@Valid @RequestBody Commands.Reason command) { return trips.lose(id,command); }
}

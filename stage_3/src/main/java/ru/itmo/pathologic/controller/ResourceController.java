package ru.itmo.pathologic.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.itmo.pathologic.service.ResourceService;
import ru.itmo.pathologic.dto.*;
import java.util.List;

/**
 * REST-маршруты: заявки, мясные партии и складская приемка. Правила операций находятся в сервисе.
 */
@RestController
@Tag(name = "Заявки, партии и приёмка")
@RequestMapping("/api")
@RequiredArgsConstructor
public class ResourceController {
    private final ResourceService resources;

    @GetMapping("/requests")
    @Operation(summary = "Список заявок на ресурсы")
    public List<Views.ResourceRequestView> requests() {
        return resources.requests();
    }

    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Подать заявку на ресурсы")
    public Views.ResourceRequestView request(@Valid @RequestBody Commands.Request command) {
        return resources.request(command);
    }

    @GetMapping("/requests/{id}/items")
    @Operation(summary = "Позиции заявки")
    public List<Views.RequestItemView> items(@PathVariable int id) {
        return resources.requestItems(id);
    }

    @PostMapping("/requests/{id}/reject")
    @Operation(summary = "Отклонить заявку")
    public Views.ResourceRequestView reject(
            @PathVariable int id, @Valid @RequestBody Commands.Reason command) {
        return resources.reject(id, command);
    }

    @GetMapping("/trips/{id}/batches")
    @Operation(summary = "Мясные партии рейса")
    public List<Views.MeatBatchView> batches(@PathVariable int id) {
        return resources.batches(id);
    }

    @PostMapping("/batches")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Зарегистрировать мясную партию")
    public Views.MeatBatchView batch(@Valid @RequestBody Commands.Batch command) {
        return resources.batch(command);
    }

    @PostMapping("/batches/{id}/inspect")
    @Operation(summary = "Проверить мясную партию")
    public Views.MeatBatchView inspect(
            @PathVariable int id, @Valid @RequestBody Commands.Inspection command) {
        return resources.inspect(id, command);
    }

    @PostMapping("/trips/{trip}/resources/{resource}/receive")
    @Operation(summary = "Принять ресурс на склад")
    public Views.StockMovementView receive(@PathVariable int trip, @PathVariable int resource) {
        return resources.receive(trip, resource);
    }
}

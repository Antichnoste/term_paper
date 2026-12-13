package ru.itmo.pathologic.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.itmo.pathologic.dto.Commands;
import ru.itmo.pathologic.entity.MeatBatch;
import ru.itmo.pathologic.entity.RequestItem;
import ru.itmo.pathologic.entity.ResourceRequest;
import ru.itmo.pathologic.entity.StockMovement;
import ru.itmo.pathologic.service.ResourceService;

@RestController
@Tag(name = "Заявки, партии и приёмка")
@RequestMapping("/api")
@RequiredArgsConstructor
public class ResourceController {
    private final ResourceService resources;

    @GetMapping("/requests")
    @Operation(summary = "Список заявок на ресурсы")
    public List<ResourceRequest> requests() {
        return resources.requests();
    }

    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Подать заявку на ресурсы")
    public ResourceRequest request(@Valid @RequestBody Commands.Request command) {
        return resources.request(command);
    }

    @GetMapping("/requests/{id}/items")
    @Operation(summary = "Позиции заявки")
    public List<RequestItem> items(@PathVariable int id) {
        return resources.requestItems(id);
    }

    @PostMapping("/requests/{id}/reject")
    @Operation(summary = "Отклонить заявку")
    public ResourceRequest reject(
            @PathVariable int id, @Valid @RequestBody Commands.Reason command) {
        return resources.reject(id, command);
    }

    @GetMapping("/trips/{id}/batches")
    @Operation(summary = "Мясные партии рейса")
    public List<MeatBatch> batches(@PathVariable int id) {
        return resources.batches(id);
    }

    @GetMapping("/batches")
    @Operation(summary = "Список мясных партий для проверки")
    public List<MeatBatch> batches() {
        return resources.batches(null);
    }

    @GetMapping("/receipts")
    @Operation(summary = "Принятые позиции груза")
    public List<StockMovement> receipts() {
        return resources.receipts();
    }

    @PostMapping("/batches")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Зарегистрировать мясную партию")
    public MeatBatch batch(@Valid @RequestBody Commands.Batch command) {
        return resources.batch(command);
    }

    @PostMapping("/batches/{id}/inspect")
    @Operation(summary = "Проверить мясную партию")
    public MeatBatch inspect(
            @PathVariable int id, @Valid @RequestBody Commands.Inspection command) {
        return resources.inspect(id, command);
    }

    @PostMapping("/trips/{trip}/resources/{resource}/receive")
    @Operation(summary = "Принять ресурс на склад")
    public StockMovement receive(@PathVariable int trip, @PathVariable int resource) {
        return resources.receive(trip, resource);
    }
}

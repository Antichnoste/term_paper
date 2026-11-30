package ru.itmo.pathologic.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.itmo.pathologic.service.ResourceService;
import ru.itmo.pathologic.dto.*;
import java.util.List;

@RestController
@RequestMapping("/api")
public class ResourceController {
    private final ResourceService resources;
    public ResourceController(ResourceService resources) { this.resources=resources; }
    @GetMapping("/requests") public List<Views.ResourceRequestView> requests() { return resources.requests(); }
    @PostMapping("/requests") @ResponseStatus(HttpStatus.CREATED)
    public Views.ResourceRequestView request(@Valid @RequestBody Commands.Request command) { return resources.request(command); }
    @GetMapping("/requests/{id}/items") public List<Views.RequestItemView> items(@PathVariable int id) { return resources.requestItems(id); }
    @PostMapping("/requests/{id}/reject") public Views.ResourceRequestView reject(@PathVariable int id,@Valid @RequestBody Commands.Reason command) { return resources.reject(id,command); }
    @GetMapping("/trips/{id}/batches") public List<Views.MeatBatchView> batches(@PathVariable int id) { return resources.batches(id); }
    @PostMapping("/batches") @ResponseStatus(HttpStatus.CREATED)
    public Views.MeatBatchView batch(@Valid @RequestBody Commands.Batch command) { return resources.batch(command); }
    @PostMapping("/batches/{id}/inspect") public Views.MeatBatchView inspect(@PathVariable int id,@Valid @RequestBody Commands.Inspection command) { return resources.inspect(id,command); }
    @PostMapping("/trips/{trip}/resources/{resource}/receive")
    public Views.StockMovementView receive(@PathVariable int trip,@PathVariable int resource) { return resources.receive(trip,resource); }
}

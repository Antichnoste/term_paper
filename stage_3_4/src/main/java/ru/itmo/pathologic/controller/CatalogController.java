package ru.itmo.pathologic.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import ru.itmo.pathologic.dto.Views;
import ru.itmo.pathologic.entity.AuditLog;
import ru.itmo.pathologic.entity.District;
import ru.itmo.pathologic.entity.ResourceType;
import ru.itmo.pathologic.entity.Warehouse;
import ru.itmo.pathologic.service.CatalogService;

@RestController
@Tag(name = "Справочники и аудит")
@RequestMapping("/api")
@RequiredArgsConstructor
public class CatalogController {
    private final CatalogService catalog;

    @GetMapping("/public/map")
    @Operation(summary = "Показать карту районов")
    @SecurityRequirements
    public List<Views.MapView> map() {
        return catalog.publicMap();
    }

    @GetMapping("/public/districts")
    @Operation(summary = "Список районов")
    @SecurityRequirements
    public List<District> districts() {
        return catalog.districts();
    }

    @GetMapping("/resources")
    @Operation(summary = "Список видов ресурсов")
    public List<ResourceType> resources() {
        return catalog.resources();
    }

    @GetMapping("/warehouses")
    @Operation(summary = "Список складов")
    public List<Warehouse> warehouses() {
        return catalog.warehouses();
    }

    @GetMapping("/stock")
    @Operation(summary = "Остатки на складах")
    public List<Views.StockView> stock() {
        return catalog.stock();
    }

    @GetMapping("/users")
    @Operation(summary = "Список пользователей")
    public List<CatalogService.UserChoice> users() {
        return catalog.users();
    }

    @GetMapping("/audit")
    @Operation(summary = "Последние записи аудита")
    public List<AuditLog> audit() {
        return catalog.audit();
    }
}

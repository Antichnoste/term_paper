package ru.itmo.pathologic.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import ru.itmo.pathologic.service.CatalogService;
import ru.itmo.pathologic.dto.Views;
import java.util.List;

/** REST-маршруты: публичная карта и справочные данные. Правила операций находятся в сервисе. */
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
    public List<Views.DistrictView> districts() {
        return catalog.districts();
    }

    @GetMapping("/resources")
    @Operation(summary = "Список видов ресурсов")
    public List<Views.ResourceTypeView> resources() {
        return catalog.resources();
    }

    @GetMapping("/warehouses")
    @Operation(summary = "Список складов")
    public List<Views.WarehouseView> warehouses() {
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
    public List<Views.AuditLogView> audit() {
        return catalog.audit();
    }
}

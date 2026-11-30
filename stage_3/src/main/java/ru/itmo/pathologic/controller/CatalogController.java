package ru.itmo.pathologic.controller;

import org.springframework.web.bind.annotation.*;
import ru.itmo.pathologic.service.CatalogService;
import ru.itmo.pathologic.dto.Views;
import java.util.List;

@RestController
@RequestMapping("/api")
public class CatalogController {
    private final CatalogService catalog;
    public CatalogController(CatalogService catalog) { this.catalog=catalog; }
    @GetMapping("/public/map") public List<Views.MapView> map() { return catalog.publicMap(); }
    @GetMapping("/public/districts") public List<Views.DistrictView> districts() { return catalog.districts(); }
    @GetMapping("/resources") public List<Views.ResourceTypeView> resources() { return catalog.resources(); }
    @GetMapping("/warehouses") public List<Views.WarehouseView> warehouses() { return catalog.warehouses(); }
    @GetMapping("/stock") public List<Views.StockView> stock() { return catalog.stock(); }
    @GetMapping("/users") public List<CatalogService.UserChoice> users() { return catalog.users(); }
    @GetMapping("/audit") public List<Views.AuditLogView> audit() { return catalog.audit(); }
}

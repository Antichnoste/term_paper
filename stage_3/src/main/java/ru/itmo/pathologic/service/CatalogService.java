package ru.itmo.pathologic.service;

import ru.itmo.pathologic.entity.*;
import java.util.ArrayList;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.PageRequest;
import ru.itmo.pathologic.repository.*;
import ru.itmo.pathologic.dto.Views;
import java.util.List;

/** Чтение справочников, публичной карты, складских остатков и аудита с учетом роли пользователя. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class CatalogService {
    private final DistrictRepository districts;
    private final ResourceTypeRepository resources;
    private final WarehouseRepository warehouses;
    private final ApplicationUserRepository users;
    private final AuditLogRepository logs;
    private final ViewRepository views;
    private final AccessPolicy access;

    public List<Views.DistrictView> districts() {
        List<Views.DistrictView> result = new ArrayList<>();
        for (District value : districts.findAll(Sort.by("districtId"))) {
            result.add(Views.view(value));
        }
        return result;
    }

    public List<Views.MapView> publicMap() {
        return views.publicMap();
    }

    public List<Views.ResourceTypeView> resources() {
        access.require("coordinator", "doctor", "storekeeper", "courier");
        List<Views.ResourceTypeView> result = new ArrayList<>();
        for (ResourceType value : resources.findAll(Sort.by("resourceTypeId"))) {
            result.add(Views.view(value));
        }
        return result;
    }

    public List<Views.WarehouseView> warehouses() {
        access.require("coordinator", "doctor", "storekeeper", "courier");
        List<Views.WarehouseView> result = new ArrayList<>();
        for (Warehouse value : warehouses.findAll(Sort.by("warehouseId"))) {
            result.add(Views.view(value));
        }
        return result;
    }

    public List<Views.StockView> stock() {
        access.require("coordinator", "doctor", "storekeeper");
        return views.stock();
    }

    public record UserChoice(Integer userId, String name, String role, Integer districtId) {}

    public List<UserChoice> users() {
        access.require("coordinator", "doctor");
        List<UserChoice> result = new ArrayList<>();
        for (ApplicationUser user : users.findAll(Sort.by("userId"))) {
            result.add(new UserChoice(
                    user.getUserId(), user.getName(), user.getRole(), user.getDistrictId()));
        }
        return result;
    }

    public List<Views.AuditLogView> audit() {
        access.require("coordinator");
        List<Views.AuditLogView> result = new ArrayList<>();
        for (AuditLog value : logs
                .findAll(
                        PageRequest.of(
                                0, 100, Sort.by("logId").descending()))) {
            result.add(Views.view(value));
        }
        return result;
    }
}

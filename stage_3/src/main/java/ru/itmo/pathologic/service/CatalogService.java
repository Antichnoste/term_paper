package ru.itmo.pathologic.service;

import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.pathologic.config.security.AccessPolicy;
import ru.itmo.pathologic.dto.Views;
import ru.itmo.pathologic.entity.*;
import ru.itmo.pathologic.repository.*;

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

    public List<District> districts() {
        return districts.findAll(Sort.by("districtId"));
    }

    public List<Views.MapView> publicMap() {
        return views.publicMap();
    }

    public List<ResourceType> resources() {
        access.require("coordinator", "doctor", "storekeeper", "courier");
        return resources.findAll(Sort.by("resourceTypeId"));
    }

    public List<Warehouse> warehouses() {
        access.require("coordinator", "doctor", "storekeeper", "courier");
        return warehouses.findAll(Sort.by("warehouseId"));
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

    public List<AuditLog> audit() {
        access.require("coordinator");
        return logs.findAll(PageRequest.of(0, 100, Sort.by("logId").descending())).getContent();
    }
}

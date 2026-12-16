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

    public record UserChoice(Integer userId, String name, String role, Integer districtId, String login,
                             Boolean exitAllowed, String permissionReason, AuditLog permissionAction) {}

    public List<UserChoice> users() {
        access.require("coordinator", "doctor", "admin");
        boolean admin = "admin".equals(access.actor().role());
        boolean coordinator = "coordinator".equals(access.actor().role());
        var permissions = coordinator ? logs.byRecord("app_user") : null;
        List<UserChoice> result = new ArrayList<>();
        for (ApplicationUser user : users.findAll(Sort.by("userId"))) {
            result.add(new UserChoice(
                    user.getUserId(), user.getName(), user.getRole(), user.getDistrictId(),
                    admin ? user.getLogin() : null,
                    coordinator ? user.getExitAllowed() : null,
                    coordinator ? user.getPermissionReason() : null,
                    coordinator ? permissions.get(user.getUserId().toString()) : null));
        }
        return result;
    }

    public List<AuditLog> audit() {
        access.require("coordinator");
        return logs.findAll(PageRequest.of(0, 100, Sort.by("logId").descending())).getContent();
    }
}

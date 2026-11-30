package ru.itmo.pathologic.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;
import ru.itmo.pathologic.repository.*;
import ru.itmo.pathologic.dto.Views;
import java.util.List;

@Service
@Transactional(readOnly=true)
public class CatalogService {
    private final DistrictRepository districts;
    private final ResourceTypeRepository resources;
    private final WarehouseRepository warehouses;
    private final ApplicationUserRepository users;
    private final AuditLogRepository logs;
    private final ViewRepository views;
    private final AccessPolicy access;
    public CatalogService(DistrictRepository districts,ResourceTypeRepository resources,WarehouseRepository warehouses,ApplicationUserRepository users,AuditLogRepository logs,ViewRepository views,AccessPolicy access) {
        this.districts=districts;this.resources=resources;this.warehouses=warehouses;this.users=users;this.logs=logs;this.views=views;this.access=access;
    }
    public List<Views.DistrictView> districts() { return districts.findAll(Sort.by("districtId")).stream().map(Views::view).toList(); }
    public List<Views.MapView> publicMap() { return views.publicMap(); }
    public List<Views.ResourceTypeView> resources() {
        access.require("coordinator","doctor","storekeeper","courier");return resources.findAll(Sort.by("resourceTypeId")).stream().map(Views::view).toList();
    }
    public List<Views.WarehouseView> warehouses() {
        access.require("coordinator","doctor","storekeeper","courier");return warehouses.findAll(Sort.by("warehouseId")).stream().map(Views::view).toList();
    }
    public List<Views.StockView> stock() { access.require("coordinator","doctor","storekeeper");return views.stock(); }
    public record UserChoice(Integer userId,String name,String role,Integer districtId) {}
    public List<UserChoice> users() {
        access.require("coordinator","doctor");return users.findAll(Sort.by("userId")).stream().map(u->new UserChoice(u.getUserId(),u.getName(),u.getRole(),u.getDistrictId())).toList();
    }
    public List<Views.AuditLogView> audit() {
        access.require("coordinator");return logs.findAll(org.springframework.data.domain.PageRequest.of(0,100,Sort.by("logId").descending())).stream().map(Views::view).toList();
    }
}

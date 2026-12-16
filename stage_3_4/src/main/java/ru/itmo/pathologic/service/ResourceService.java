package ru.itmo.pathologic.service;

import java.util.HashSet;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.pathologic.config.security.AccessPolicy;
import ru.itmo.pathologic.dto.Commands;
import ru.itmo.pathologic.entity.*;
import ru.itmo.pathologic.repository.*;

@Service
@Transactional
@RequiredArgsConstructor
public class ResourceService {
    private final ResourceRequestRepository requests;
    private final RequestItemRepository items;
    private final ResourceTypeRepository resources;
    private final DistrictRepository districts;
    private final CourierTripRepository trips;
    private final MeatBatchRepository batches;
    private final StockMovementRepository movements;
    private final CriticalOperations operations;
    private final AccessPolicy access;
    private final AuditLogRepository auditLog;

    public ResourceRequest request(Commands.Request command) {
        access.require("coordinator", "doctor");
        districts.findById(command.districtId()).orElseThrow(BusinessException::missing);
        distinct(command.items());
        ResourceRequest value = new ResourceRequest();
        value.setDistrictId(command.districtId());
        value.setRequesterId(access.userId());
        value.setReason(command.reason());
        value.setStatus("new");
        value = requests.saveAndFlush(value);
        for (Commands.Amount line : command.items()) {
            resources.findById(line.resourceTypeId()).orElseThrow(BusinessException::missing);
            RequestItem item = new RequestItem();
            item.setId(new RequestItemId(value.getRequestId(), line.resourceTypeId()));
            item.setQuantity(line.quantity());
            items.save(item);
        }
        items.flush();
        auditLog.add(access.userId(), "resource_request", "INSERT", value.getRequestId());
        return value;
    }

    static void distinct(List<Commands.Amount> lines) {
        HashSet<Integer> resourceIds = new HashSet<>();
        for (Commands.Amount line : lines) {
            if (!resourceIds.add(line.resourceTypeId())) {
                throw BusinessException.invalid("Ресурс не должен повторяться в грузе или заявке");
            }
        }
    }

    public ResourceRequest reject(int id, Commands.Reason command) {
        access.require("storekeeper");
        ResourceRequest value = requests.lockById(id).orElseThrow(BusinessException::missing);
        if (!List.of("new", "assigned").contains(value.getStatus()))
            throw BusinessException.conflict("Заявку уже нельзя отклонить");
        for (CourierTrip trip : trips.findByRequestId(id)) {
            if (List.of("planned", "accepted").contains(trip.getStatus())) {
                trip.setStatus("cancelled");
                trip.setResult("Заявка отклонена: " + command.reason());
                trips.save(trip);
                auditLog.add(access.userId(), "courier_trip", "CANCEL", trip.getTripId());
            } else if (!List.of("cancelled", "lost").contains(trip.getStatus()))
                throw BusinessException.conflict("Рейс уже отправлен");
        }
        value.setStatus("rejected");
        value.setRejectionReason(command.reason());
        value = requests.saveAndFlush(value);
        auditLog.add(access.userId(), "resource_request", "REJECT", id);
        return value;
    }

    public MeatBatch batch(Commands.Batch command) {
        access.require("storekeeper");
        CourierTrip trip = trips.lockById(command.tripId()).orElseThrow(BusinessException::missing);
        BusinessException.requireState(trip.getStatus(), "returned");
        if (!"abattoir".equals(trip.getKind()))
            throw BusinessException.invalid("Мясная партия должна относиться к рейсу на бойню");
        MeatBatch value = new MeatBatch();
        value.setTripId(command.tripId());
        value.setResourceTypeId(command.resourceTypeId());
        value.setBatchNumber(command.batchNumber());
        value.setQuantity(command.quantity());
        value = batches.saveAndFlush(value);
        auditLog.add(access.userId(), "meat_batch", "INSERT", value.getBatchId());
        return value;
    }

    public MeatBatch inspect(int id, Commands.Inspection command) {
        access.require("doctor");
        MeatBatch value = batches.lockById(id).orElseThrow(BusinessException::missing);
        if (value.getInspectionStatus() != null)
            throw BusinessException.conflict("Партия уже проверена");
        value.setInspectedBy(access.userId());
        value.setInspectionStatus(command.inspectionStatus());
        value.setConclusion(command.conclusion());
        value = batches.saveAndFlush(value);
        auditLog.add(access.userId(), "meat_batch", "INSPECT", id);
        return value;
    }

    public StockMovement receive(int trip, int resource) {
        access.require("storekeeper");
        int id = operations.receiveResource(trip, resource, access.userId());
        return movements.findById(id).orElseThrow(BusinessException::missing);
    }

    @Transactional(readOnly = true)
    public List<ResourceRequest> requests() {
        access.require("coordinator", "doctor", "storekeeper");
        var rows = requests.findAll(Sort.by("requestId"));
        var actions = auditLog.byRecord("resource_request");
        rows.forEach(r -> r.setLastAction(actions.get(r.getRequestId().toString())));
        return rows;
    }

    @Transactional(readOnly = true)
    public List<RequestItem> requestItems(int id) {
        access.require("coordinator", "doctor", "storekeeper");
        return items.findByIdRequestId(id);
    }

    @Transactional(readOnly = true)
    public List<MeatBatch> batches(Integer trip) {
        access.require("coordinator", "doctor", "storekeeper");
        var rows = trip == null ? batches.findAll(Sort.by("batchId").descending()) : batches.findByTripId(trip);
        var actions = auditLog.byRecord("meat_batch");
        rows.forEach(b -> b.setLastAction(actions.get(b.getBatchId().toString())));
        return rows;
    }

    @Transactional(readOnly = true)
    public List<StockMovement> receipts() {
        access.require("storekeeper");
        return movements.findByOperation("receipt");
    }
}

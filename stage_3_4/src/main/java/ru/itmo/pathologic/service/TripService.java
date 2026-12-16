package ru.itmo.pathologic.service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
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
public class TripService {
    private final CourierTripRepository trips;
    private final TripItemRepository items;
    private final ApplicationUserRepository users;
    private final ResourceTypeRepository resources;
    private final WarehouseRepository warehouses;
    private final ResourceRequestRepository requests;
    private final CriticalOperations operations;
    private final AccessPolicy access;
    private final AuditLogRepository auditLog;

    public CourierTrip create(Commands.Trip command) {
        access.require("coordinator");
        ApplicationUser courier = users.lockById(command.courierId()).orElseThrow(BusinessException::missing);
        if (!"courier".equals(courier.getRole()))
            throw BusinessException.invalid("Исполнитель рейса должен быть курьером");
        if ("district".equals(command.kind())) {
            if (command.requestId() == null || command.toWarehouseId() == null)
                throw BusinessException.invalid("Нужны заявка и склад назначения");
            ResourceRequest request =
                    requests.lockById(command.requestId()).orElseThrow(BusinessException::missing);
            if (!List.of("new", "assigned").contains(request.getStatus()))
                throw BusinessException.conflict("Заявка недоступна для назначения");
            for (CourierTrip existingTrip : trips.findByRequestId(request.getRequestId())) {
                if (!List.of("cancelled", "lost").contains(existingTrip.getStatus())) {
                    throw BusinessException.conflict("На заявку уже назначен рейс");
                }
            }
            Warehouse warehouse =
                    warehouses
                            .findById(command.toWarehouseId())
                            .orElseThrow(BusinessException::missing);
            if (warehouse.getIsCentral()
                    || !warehouse.getDistrictId().equals(request.getDistrictId()))
                throw BusinessException.invalid("Нужен нецентральный склад района заявки");
            request.setStatus("assigned");
            requests.save(request);
            auditLog.add(access.userId(), "resource_request", "ASSIGN", request.getRequestId());
        } else if (command.requestId() != null || command.toWarehouseId() != null)
            throw BusinessException.invalid(
                    "У рейса к станции или бойне нет заявки и склада района");
        CourierTrip trip = new CourierTrip();
        trip.setKind(command.kind());
        trip.setPickupPoint(command.pickupPoint());
        trip.setCourierId(command.courierId());
        trip.setCoordinatorId(access.userId());
        trip.setRequestId(command.requestId());
        trip.setToWarehouseId(command.toWarehouseId());
        trip.setStatus("planned");
        trip = trips.saveAndFlush(trip);
        putCargo(trip, command.items());
        auditLog.add(access.userId(), "courier_trip", "INSERT", trip.getTripId());
        return trip;
    }

    private void putCargo(CourierTrip trip, List<Commands.Amount> lines) {
        ResourceService.distinct(lines);
        Map<Integer, TripItem> existing = new HashMap<>();
        for (TripItem item : items.findByIdTripId(trip.getTripId())) {
            existing.put(item.getResourceTypeId(), item);
        }
        HashSet<Integer> selected = new HashSet<>();
        for (Commands.Amount line : lines) {
            ResourceType resource =
                    resources
                            .findById(line.resourceTypeId())
                            .orElseThrow(BusinessException::missing);
            if (!"district".equals(trip.getKind())
                    && ("abattoir".equals(trip.getKind()) != resource.getIsMeat()))
                throw BusinessException.invalid("Вид ресурса не соответствует рейсу");
            selected.add(line.resourceTypeId());
            TripItem value = existing.get(line.resourceTypeId());
            if (value == null) {
                value = new TripItem();
                value.setId(new TripItemId(trip.getTripId(), line.resourceTypeId()));
            }
            value.setPlannedQuantity(line.quantity());
            items.save(value);
        }
        for (TripItem item : existing.values()) {
            if (!selected.contains(item.getResourceTypeId())) {
                items.delete(item);
            }
        }
        items.flush();
    }

    public List<TripItem> cargo(int id, Commands.Cargo command) {
        access.require("storekeeper");
        CourierTrip trip = trips.lockById(id).orElseThrow(BusinessException::missing);
        if (!"district".equals(trip.getKind())
                || !List.of("planned", "accepted").contains(trip.getStatus()))
            throw BusinessException.conflict("Груз доставки уже нельзя изменить");
        putCargo(trip, command.items());
        auditLog.add(access.userId(), "courier_trip", "CARGO", id);
        return items.findByIdTripId(id);
    }

    private CourierTrip assigned(int id) {
        access.require("courier");
        CourierTrip trip = trips.lockById(id).orElseThrow(BusinessException::missing);
        access.owner(trip.getCourierId());
        return trip;
    }

    public CourierTrip accept(int id) {
        CourierTrip trip = assigned(id);
        BusinessException.requireState(trip.getStatus(), "planned");
        trip.setStatus("accepted");
        trip = trips.saveAndFlush(trip);
        auditLog.add(access.userId(), "courier_trip", "ACCEPT", id);
        return trip;
    }

    public CourierTrip depart(int id) {
        CourierTrip trip = assigned(id);
        BusinessException.requireState(trip.getStatus(), "accepted");
        if ("district".equals(trip.getKind()))
            throw BusinessException.conflict("Дождитесь выдачи груза кладовщиком");
        if (items.findByIdTripId(id).isEmpty())
            throw BusinessException.conflict("Плановый груз не указан");
        trip.setStatus("in_transit");
        trip = trips.saveAndFlush(trip);
        auditLog.add(access.userId(), "courier_trip", "DEPART", id);
        return trip;
    }

    public CourierTrip dispatch(int id) {
        access.require("storekeeper");
        requests.lockForTrip(id);
        CourierTrip trip = trips.lockById(id).orElseThrow(BusinessException::missing);
        BusinessException.requireState(trip.getStatus(), "accepted");
        if (!"district".equals(trip.getKind()))
            throw BusinessException.invalid("Выдача доступна только для доставки в район");
        operations.dispatchDelivery(id, access.userId());
        auditLog.add(access.userId(), "resource_request", "DISPATCH", trip.getRequestId());
        return trips.findById(id).orElseThrow(BusinessException::missing);
    }

    public CourierTrip finish(int id, Commands.FinishTrip command) {
        CourierTrip trip = assigned(id);
        BusinessException.requireState(trip.getStatus(), "in_transit");
        if ("district".equals(trip.getKind())) {
            if (!command.items().isEmpty())
                throw BusinessException.invalid("Доставляется ранее выданный груз");
        } else {
            saveActualQuantities(id, command.items());
        }
        operations.finishTrip(id, command.confirmation(), access.userId());
        if (trip.getRequestId() != null)
            auditLog.add(access.userId(), "resource_request", "FINISH", trip.getRequestId());
        return trips.findById(id).orElseThrow(BusinessException::missing);
    }

    private void saveActualQuantities(int tripId, List<Commands.Actual> lines) {
        Map<Integer, BigDecimal> quantities = new HashMap<>();
        for (Commands.Actual line : lines) {
            if (quantities.containsKey(line.resourceTypeId())) {
                throw BusinessException.invalid("Ресурс повторяется");
            }
            quantities.put(line.resourceTypeId(), line.quantity());
        }

        List<TripItem> cargo = items.findByIdTripId(tripId);
        if (cargo.isEmpty() || cargo.size() != quantities.size()) {
            throw BusinessException.invalid("Нужно указать фактическое количество каждой позиции");
        }
        for (TripItem item : cargo) {
            if (!quantities.containsKey(item.getResourceTypeId())) {
                throw BusinessException.invalid("Нужно указать фактическое количество каждой позиции");
            }
            item.setActualQuantity(quantities.get(item.getResourceTypeId()));
            items.save(item);
        }
    }

    public CourierTrip cancel(int id, Commands.Reason command) {
        access.require("coordinator", "courier");
        requests.lockForTrip(id);
        CourierTrip trip = trips.lockById(id).orElseThrow(BusinessException::missing);
        if ("courier".equals(access.actor().role())) access.owner(trip.getCourierId());
        if (!List.of("planned", "accepted").contains(trip.getStatus()))
            throw BusinessException.conflict("Рейс уже отправлен");
        trip.setStatus("cancelled");
        trip.setResult(command.reason());
        trip = trips.saveAndFlush(trip);
        releaseRequest(trip);
        auditLog.add(access.userId(), "courier_trip", "CANCEL", id);
        return trip;
    }

    public CourierTrip lose(int id, Commands.Reason command) {
        CourierTrip trip = assigned(id);
        BusinessException.requireState(trip.getStatus(), "in_transit");
        trip.setStatus("lost");
        trip.setResult(command.reason());
        trip = trips.saveAndFlush(trip);
        releaseRequest(trip);
        auditLog.add(access.userId(), "courier_trip", "LOST", id);
        return trip;
    }

    private void releaseRequest(CourierTrip trip) {
        if (trip.getRequestId() != null) {
            ResourceRequest request =
                    requests.lockById(trip.getRequestId()).orElseThrow(BusinessException::missing);
            request.setStatus("new");
            requests.save(request);
            auditLog.add(access.userId(), "resource_request", "REOPEN", request.getRequestId());
        }
    }

    private void readable(CourierTrip trip) {
        access.require("coordinator", "storekeeper", "courier");
        if ("courier".equals(access.actor().role())) access.owner(trip.getCourierId());
    }

    @Transactional(readOnly = true)
    public CourierTrip trip(int id) {
        CourierTrip trip = trips.findById(id).orElseThrow(BusinessException::missing);
        readable(trip);
        return trip;
    }

    @Transactional(readOnly = true)
    public List<TripItem> items(int id) {
        trip(id);
        return items.findByIdTripId(id);
    }

    @Transactional(readOnly = true)
    public List<CourierTrip> trips() {
        access.require("coordinator", "storekeeper", "courier");
        var rows = "courier".equals(access.actor().role())
                ? trips.findByCourierIdOrderByCreatedAtDesc(access.userId())
                : trips.findAll(Sort.by("tripId"));
        var actions = auditLog.byRecord("courier_trip");
        rows.forEach(t -> t.setLastAction(actions.get(t.getTripId().toString())));
        return rows;
    }
}

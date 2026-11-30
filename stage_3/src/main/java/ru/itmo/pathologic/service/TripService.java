package ru.itmo.pathologic.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;
import ru.itmo.pathologic.repository.*;
import ru.itmo.pathologic.entity.*;
import ru.itmo.pathologic.dto.*;
import java.util.List;
import java.util.HashSet;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.Map;
import java.math.BigDecimal;

/** Назначение рейсов и переходы их состояний. Складские движения проводятся процедурами БД. */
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
    private final AuditLogRepository logs;
    private final CriticalOperations operations;
    private final AccessPolicy access;
    private final PersistenceSupport store;

    /**
     * Для доставки блокируем заявку: два координатора не должны назначить на нее разные активные
     * рейсы.
     */
    public Views.CourierTripView create(Commands.Trip command) {
        access.require("coordinator");
        ResourceService.distinct(command.items());
        ApplicationUser courier = users.findById(command.courierId()).orElseThrow(BusinessException::missing);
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
        trip = store.save(trips, trip);
        putCargo(trip, command.items());
        store.audit(logs, access.userId(), "courier_trip", "INSERT", trip.getTripId());
        return Views.view(trip);
    }

    /**
     * Существующие позиции обновляются по составному ключу; проведенный груз защищают также
     * триггеры БД.
     */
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

    /** Кладовщик может менять комплект доставки только до отправления. */
    public List<Views.TripItemView> cargo(int id, Commands.Cargo command) {
        access.require("storekeeper");
        CourierTrip trip = trips.lockById(id).orElseThrow(BusinessException::missing);
        if (!"district".equals(trip.getKind())
                || !List.of("planned", "accepted").contains(trip.getStatus()))
            throw BusinessException.conflict("Груз доставки уже нельзя изменить");
        putCargo(trip, command.items());
        store.audit(logs, access.userId(), "courier_trip", "CARGO", id);
        return cargoViews(id);
    }

    /** Курьер может выполнять только назначенное ему задание; строка рейса блокируется. */
    private CourierTrip assigned(int id) {
        access.require("courier");
        CourierTrip trip = trips.lockById(id).orElseThrow(BusinessException::missing);
        access.owner(trip.getCourierId());
        return trip;
    }

    public Views.CourierTripView accept(int id) {
        CourierTrip trip = assigned(id);
        AccessPolicy.state(trip.getStatus(), "planned");
        trip.setStatus("accepted");
        trip = store.save(trips, trip);
        store.audit(logs, access.userId(), "courier_trip", "ACCEPT", id);
        return Views.view(trip);
    }

    public Views.CourierTripView depart(int id) {
        CourierTrip trip = assigned(id);
        AccessPolicy.state(trip.getStatus(), "accepted");
        if ("district".equals(trip.getKind()))
            throw BusinessException.conflict(
                    "Груз доставки передает кладовщик через dispatch_delivery");
        if (items.findByIdTripId(id).isEmpty())
            throw BusinessException.conflict("Плановый груз не указан");
        trip.setStatus("in_transit");
        trip = store.save(trips, trip);
        store.audit(logs, access.userId(), "courier_trip", "DEPART", id);
        return Views.view(trip);
    }

    /**
     * Выдача и списание запаса выполняются одной процедурой, чтобы не оставить частичных движений.
     */
    public Views.CourierTripView dispatch(int id) {
        access.require("storekeeper");
        CourierTrip trip = trips.lockById(id).orElseThrow(BusinessException::missing);
        AccessPolicy.state(trip.getStatus(), "accepted");
        if (!"district".equals(trip.getKind()))
            throw BusinessException.invalid("Выдача доступна только для доставки в район");
        operations.dispatchDelivery(id, access.userId());
        return Views.view(trips.findById(id).orElseThrow(BusinessException::missing));
    }

    /** У возвращения нужен факт по каждой позиции; доставка использует уже выданный груз. */
    public Views.CourierTripView finish(int id, Commands.FinishTrip command) {
        CourierTrip trip = assigned(id);
        AccessPolicy.state(trip.getStatus(), "in_transit");
        if ("district".equals(trip.getKind())) {
            if (!command.items().isEmpty())
                throw BusinessException.invalid("Доставляется ранее выданный груз");
        } else {
            saveActualQuantities(id, command.items());
        }
        operations.finishTrip(id, command.confirmation(), access.userId());
        return Views.view(trips.findById(id).orElseThrow(BusinessException::missing));
    }

    private void saveActualQuantities(int tripId, List<Commands.Actual> lines) {
        Map<Integer, BigDecimal> quantities = new HashMap<>();
        for (Commands.Actual line : lines) {
            if (quantities.containsKey(line.resourceTypeId())) {
                throw BusinessException.invalid("Ресурс повторяется");
            }
            quantities.put(line.resourceTypeId(), line.quantity());
        }

        // В отчете курьера должны быть ровно те позиции, которые указаны в плане рейса.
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

    /** До отправления запас еще не списан, поэтому можно отменить рейс и освободить заявку. */
    public Views.CourierTripView cancel(int id, Commands.Reason command) {
        access.require("coordinator", "courier");
        CourierTrip trip = trips.lockById(id).orElseThrow(BusinessException::missing);
        if ("courier".equals(access.actor().role())) access.owner(trip.getCourierId());
        if (!List.of("planned", "accepted").contains(trip.getStatus()))
            throw BusinessException.conflict("Рейс уже отправлен");
        trip.setStatus("cancelled");
        trip.setResult(command.reason());
        trip = store.save(trips, trip);
        releaseRequest(trip);
        store.audit(logs, access.userId(), "courier_trip", "CANCEL", id);
        return Views.view(trip);
    }

    /** Потеря в пути освобождает заявку для нового рейса, но не возвращает уже списанный запас. */
    public Views.CourierTripView lose(int id, Commands.Reason command) {
        CourierTrip trip = assigned(id);
        AccessPolicy.state(trip.getStatus(), "in_transit");
        trip.setStatus("lost");
        trip.setResult(command.reason());
        trip = store.save(trips, trip);
        releaseRequest(trip);
        store.audit(logs, access.userId(), "courier_trip", "LOST", id);
        return Views.view(trip);
    }

    private void releaseRequest(CourierTrip trip) {
        if (trip.getRequestId() != null) {
            ResourceRequest request =
                    requests.lockById(trip.getRequestId()).orElseThrow(BusinessException::missing);
            request.setStatus("new");
            requests.save(request);
        }
    }

    private void readable(CourierTrip trip) {
        access.require("coordinator", "storekeeper", "courier");
        if ("courier".equals(access.actor().role())) access.owner(trip.getCourierId());
    }

    @Transactional(readOnly = true)
    public Views.CourierTripView trip(int id) {
        CourierTrip trip = trips.findById(id).orElseThrow(BusinessException::missing);
        readable(trip);
        return Views.view(trip);
    }

    @Transactional(readOnly = true)
    public List<Views.TripItemView> items(int id) {
        trip(id);
        return cargoViews(id);
    }

    private List<Views.TripItemView> cargoViews(int id) {
        List<Views.TripItemView> result = new ArrayList<>();
        for (TripItem item : items.findByIdTripId(id)) {
            result.add(Views.view(item));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<Views.CourierTripView> trips() {
        access.require("coordinator", "storekeeper", "courier");
        List<CourierTrip> availableTrips;
        if ("courier".equals(access.actor().role())) {
            availableTrips = trips.findByCourierIdOrderByCreatedAtDesc(access.userId());
        } else {
            availableTrips = trips.findAll(Sort.by("tripId"));
        }
        List<Views.CourierTripView> result = new ArrayList<>();
        for (CourierTrip trip : availableTrips) {
            result.add(Views.view(trip));
        }
        return result;
    }
}

package ru.itmo.pathologic.service;

import java.util.ArrayList;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;
import ru.itmo.pathologic.repository.*;
import ru.itmo.pathologic.entity.*;
import ru.itmo.pathologic.dto.*;
import java.util.List;
import java.util.HashSet;

/** Заявки на ресурсы, проверка мясных партий и складская приемка через функцию БД. */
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
    private final AuditLogRepository logs;
    private final CriticalOperations operations;
    private final AccessPolicy access;
    private final PersistenceSupport store;

    /** Заявка и все ее позиции сохраняются в одной транзакции. */
    public Views.ResourceRequestView request(Commands.Request command) {
        access.require("coordinator", "doctor");
        districts.findById(command.districtId()).orElseThrow(BusinessException::missing);
        distinct(command.items());
        ResourceRequest value = new ResourceRequest();
        value.setDistrictId(command.districtId());
        value.setRequesterId(access.userId());
        value.setReason(command.reason());
        value.setStatus("new");
        value = store.save(requests, value);
        for (Commands.Amount line : command.items()) {
            resources.findById(line.resourceTypeId()).orElseThrow(BusinessException::missing);
            RequestItem item = new RequestItem();
            item.setId(new RequestItemId(value.getRequestId(), line.resourceTypeId()));
            item.setQuantity(line.quantity());
            items.save(item);
        }
        items.flush();
        store.audit(logs, access.userId(), "resource_request", "INSERT", value.getRequestId());
        return Views.view(value);
    }

    static void distinct(List<Commands.Amount> lines) {
        HashSet<Integer> resourceIds = new HashSet<>();
        for (Commands.Amount line : lines) {
            // add возвращает false, если такой идентификатор уже был в наборе.
            if (!resourceIds.add(line.resourceTypeId())) {
                throw BusinessException.invalid("Ресурс не должен повторяться в грузе или заявке");
            }
        }
    }

    /** Отклонение назначенной заявки одновременно отменяет еще не отправленный рейс. */
    public Views.ResourceRequestView reject(int id, Commands.Reason command) {
        access.require("storekeeper");
        ResourceRequest value = requests.lockById(id).orElseThrow(BusinessException::missing);
        if (!List.of("new", "assigned").contains(value.getStatus()))
            throw BusinessException.conflict("Заявку уже нельзя отклонить");
        for (CourierTrip trip : trips.findByRequestId(id)) {
            if (List.of("planned", "accepted").contains(trip.getStatus())) {
                trip.setStatus("cancelled");
                trip.setResult("Заявка отклонена: " + command.reason());
                trips.save(trip);
            } else if (!List.of("cancelled", "lost").contains(trip.getStatus()))
                throw BusinessException.conflict("Рейс уже отправлен");
        }
        value.setStatus("rejected");
        value.setRejectionReason(command.reason());
        value = store.save(requests, value);
        store.audit(logs, access.userId(), "resource_request", "REJECT", id);
        return Views.view(value);
    }

    /** Регистрировать партии можно только для фактического груза вернувшегося рейса к бойне. */
    public Views.MeatBatchView batch(Commands.Batch command) {
        access.require("storekeeper");
        CourierTrip trip = trips.lockById(command.tripId()).orElseThrow(BusinessException::missing);
        AccessPolicy.state(trip.getStatus(), "returned");
        if (!"abattoir".equals(trip.getKind()))
            throw BusinessException.invalid("Мясная партия должна относиться к рейсу на бойню");
        MeatBatch value = new MeatBatch();
        value.setTripId(command.tripId());
        value.setResourceTypeId(command.resourceTypeId());
        value.setBatchNumber(command.batchNumber());
        value.setQuantity(command.quantity());
        value = store.save(batches, value);
        store.audit(logs, access.userId(), "meat_batch", "INSERT", value.getBatchId());
        return Views.view(value);
    }

    /** Решение, врач и заключение записываются вместе. Повторное решение не допускается. */
    public Views.MeatBatchView inspect(int id, Commands.Inspection command) {
        access.require("doctor");
        MeatBatch value = batches.lockById(id).orElseThrow(BusinessException::missing);
        if (value.getInspectionStatus() != null)
            throw BusinessException.conflict("Партия уже проверена");
        value.setInspectedBy(access.userId());
        value.setInspectionStatus(command.inspectionStatus());
        value.setConclusion(command.conclusion());
        value = store.save(batches, value);
        store.audit(logs, access.userId(), "meat_batch", "INSPECT", id);
        return Views.view(value);
    }

    /** Функция БД проверяет комплектность партий и зачисляет только допущенное количество. */
    public Views.StockMovementView receive(int trip, int resource) {
        access.require("storekeeper");
        int id = operations.receiveResource(trip, resource, access.userId());
        return Views.view(movements.findById(id).orElseThrow(BusinessException::missing));
    }

    @Transactional(readOnly = true)
    public List<Views.ResourceRequestView> requests() {
        access.require("coordinator", "doctor", "storekeeper");
        List<Views.ResourceRequestView> result = new ArrayList<>();
        for (ResourceRequest value : requests.findAll(Sort.by("requestId"))) {
            result.add(Views.view(value));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<Views.RequestItemView> requestItems(int id) {
        access.require("coordinator", "doctor", "storekeeper");
        List<Views.RequestItemView> result = new ArrayList<>();
        for (RequestItem value : items.findByIdRequestId(id)) {
            result.add(Views.view(value));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<Views.MeatBatchView> batches(int trip) {
        access.require("coordinator", "doctor", "storekeeper");
        List<Views.MeatBatchView> result = new ArrayList<>();
        for (MeatBatch value : batches.findByTripId(trip)) {
            result.add(Views.view(value));
        }
        return result;
    }
}

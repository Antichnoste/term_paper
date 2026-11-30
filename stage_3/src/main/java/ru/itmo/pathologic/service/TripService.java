package ru.itmo.pathologic.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;
import ru.itmo.pathologic.repository.*;
import ru.itmo.pathologic.entity.*;
import ru.itmo.pathologic.dto.*;
import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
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
    public TripService(CourierTripRepository trips,TripItemRepository items,ApplicationUserRepository users,ResourceTypeRepository resources,WarehouseRepository warehouses,ResourceRequestRepository requests,AuditLogRepository logs,CriticalOperations operations,AccessPolicy access,PersistenceSupport store) {
        this.trips=trips;this.items=items;this.users=users;this.resources=resources;this.warehouses=warehouses;this.requests=requests;this.logs=logs;this.operations=operations;this.access=access;this.store=store;
    }
    public Views.CourierTripView create(Commands.Trip command) {
        access.require("coordinator");ResourceService.distinct(command.items());
        var courier=users.findById(command.courierId()).orElseThrow(BusinessException::missing);
        if(!"courier".equals(courier.getRole()))throw BusinessException.invalid("Исполнитель рейса должен быть курьером");
        if("district".equals(command.kind())) {
            if(command.requestId()==null||command.toWarehouseId()==null)throw BusinessException.invalid("Нужны заявка и склад назначения");
            var request=requests.lockById(command.requestId()).orElseThrow(BusinessException::missing);
            if(!List.of("new","assigned").contains(request.getStatus()))throw BusinessException.conflict("Заявка недоступна для назначения");
            if(trips.findByRequestId(request.getRequestId()).stream().anyMatch(t->!List.of("cancelled","lost").contains(t.getStatus())))throw BusinessException.conflict("На заявку уже назначен рейс");
            var warehouse=warehouses.findById(command.toWarehouseId()).orElseThrow(BusinessException::missing);
            if(warehouse.getIsCentral()||!warehouse.getDistrictId().equals(request.getDistrictId()))throw BusinessException.invalid("Нужен нецентральный склад района заявки");
            request.setStatus("assigned");requests.save(request);
        } else if(command.requestId()!=null||command.toWarehouseId()!=null)throw BusinessException.invalid("У рейса к станции или бойне нет заявки и склада района");
        var trip=new CourierTrip();trip.setKind(command.kind());trip.setPickupPoint(command.pickupPoint());trip.setCourierId(command.courierId());trip.setCoordinatorId(access.userId());
        trip.setRequestId(command.requestId());trip.setToWarehouseId(command.toWarehouseId());trip.setStatus("planned");trip=store.save(trips,trip);
        putCargo(trip,command.items());store.audit(logs,access.userId(),"courier_trip","INSERT",trip.getTripId());return Views.view(trip);
    }
    private void putCargo(CourierTrip trip,List<Commands.Amount> lines) {
        ResourceService.distinct(lines);
        Map<Integer,TripItem> existing=items.findByIdTripId(trip.getTripId()).stream().collect(Collectors.toMap(TripItem::getResourceTypeId,Function.identity()));
        var selected=new HashSet<Integer>();
        for(var line:lines) {
            var resource=resources.findById(line.resourceTypeId()).orElseThrow(BusinessException::missing);
            if(!"district".equals(trip.getKind())&&("abattoir".equals(trip.getKind())!=resource.getIsMeat()))throw BusinessException.invalid("Вид ресурса не соответствует рейсу");
            selected.add(line.resourceTypeId());var value=existing.getOrDefault(line.resourceTypeId(),new TripItem());
            value.setId(new TripItemId(trip.getTripId(),line.resourceTypeId()));value.setPlannedQuantity(line.quantity());items.save(value);
        }
        existing.forEach((id,value)->{if(!selected.contains(id))items.delete(value);});items.flush();
    }
    public List<Views.TripItemView> cargo(int id,Commands.Cargo command) {
        access.require("storekeeper");var trip=trips.lockById(id).orElseThrow(BusinessException::missing);
        if(!"district".equals(trip.getKind())||!List.of("planned","accepted").contains(trip.getStatus()))throw BusinessException.conflict("Груз доставки уже нельзя изменить");
        putCargo(trip,command.items());store.audit(logs,access.userId(),"courier_trip","CARGO",id);return items.findByIdTripId(id).stream().map(Views::view).toList();
    }
    private CourierTrip assigned(int id) { access.require("courier");var trip=trips.lockById(id).orElseThrow(BusinessException::missing);access.owner(trip.getCourierId());return trip; }
    public Views.CourierTripView accept(int id) {
        var trip=assigned(id);AccessPolicy.state(trip.getStatus(),"planned");trip.setStatus("accepted");trip=store.save(trips,trip);store.audit(logs,access.userId(),"courier_trip","ACCEPT",id);return Views.view(trip);
    }
    public Views.CourierTripView depart(int id) {
        var trip=assigned(id);AccessPolicy.state(trip.getStatus(),"accepted");
        if("district".equals(trip.getKind()))throw BusinessException.conflict("Груз доставки передает кладовщик через dispatch_delivery");
        if(items.findByIdTripId(id).isEmpty())throw BusinessException.conflict("Плановый груз не указан");
        trip.setStatus("in_transit");trip=store.save(trips,trip);store.audit(logs,access.userId(),"courier_trip","DEPART",id);return Views.view(trip);
    }
    public Views.CourierTripView dispatch(int id) {
        access.require("storekeeper");var trip=trips.lockById(id).orElseThrow(BusinessException::missing);AccessPolicy.state(trip.getStatus(),"accepted");
        if(!"district".equals(trip.getKind()))throw BusinessException.invalid("Выдача доступна только для доставки в район");
        operations.dispatchDelivery(id,access.userId());return Views.view(trips.findById(id).orElseThrow(BusinessException::missing));
    }
    public Views.CourierTripView finish(int id,Commands.FinishTrip command) {
        var trip=assigned(id);AccessPolicy.state(trip.getStatus(),"in_transit");
        if("district".equals(trip.getKind())) {
            if(!command.items().isEmpty())throw BusinessException.invalid("Доставляется ранее выданный груз");
        } else {
            var cargo=items.findByIdTripId(id);
            if(command.items().stream().map(Commands.Actual::resourceTypeId).distinct().count()!=command.items().size())throw BusinessException.invalid("Ресурс повторяется");
            var actual=command.items().stream().collect(Collectors.toMap(Commands.Actual::resourceTypeId,Commands.Actual::quantity));
            if(cargo.isEmpty()||cargo.size()!=actual.size()||cargo.stream().anyMatch(i->!actual.containsKey(i.getResourceTypeId())))throw BusinessException.invalid("Нужно указать фактическое количество каждой позиции");
            cargo.forEach(i->{i.setActualQuantity(actual.get(i.getResourceTypeId()));items.save(i);});
        }
        operations.finishTrip(id,command.confirmation(),access.userId());return Views.view(trips.findById(id).orElseThrow(BusinessException::missing));
    }
    public Views.CourierTripView cancel(int id,Commands.Reason command) {
        access.require("coordinator","courier");var trip=trips.lockById(id).orElseThrow(BusinessException::missing);
        if("courier".equals(access.actor().role()))access.owner(trip.getCourierId());
        if(!List.of("planned","accepted").contains(trip.getStatus()))throw BusinessException.conflict("Рейс уже отправлен");
        trip.setStatus("cancelled");trip.setResult(command.reason());trip=store.save(trips,trip);releaseRequest(trip);
        store.audit(logs,access.userId(),"courier_trip","CANCEL",id);return Views.view(trip);
    }
    public Views.CourierTripView lose(int id,Commands.Reason command) {
        var trip=assigned(id);AccessPolicy.state(trip.getStatus(),"in_transit");trip.setStatus("lost");trip.setResult(command.reason());trip=store.save(trips,trip);releaseRequest(trip);
        store.audit(logs,access.userId(),"courier_trip","LOST",id);return Views.view(trip);
    }
    private void releaseRequest(CourierTrip trip) {
        if(trip.getRequestId()!=null) {var request=requests.lockById(trip.getRequestId()).orElseThrow(BusinessException::missing);request.setStatus("new");requests.save(request);}
    }
    private void readable(CourierTrip trip) { access.require("coordinator","storekeeper","courier");if("courier".equals(access.actor().role()))access.owner(trip.getCourierId()); }
    @Transactional(readOnly=true)
    public Views.CourierTripView trip(int id) { var trip=trips.findById(id).orElseThrow(BusinessException::missing);readable(trip);return Views.view(trip); }
    @Transactional(readOnly=true)
    public List<Views.TripItemView> items(int id) { trip(id);return items.findByIdTripId(id).stream().map(Views::view).toList(); }
    @Transactional(readOnly=true)
    public List<Views.CourierTripView> trips() {
        access.require("coordinator","storekeeper","courier");return ("courier".equals(access.actor().role())?trips.findByCourierIdOrderByCreatedAtDesc(access.userId()):trips.findAll(Sort.by("tripId"))).stream().map(Views::view).toList();
    }
}

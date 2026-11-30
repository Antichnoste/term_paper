package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name="courier_trip")
public class CourierTrip {
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    @Column(name="trip_id", nullable=false)
    private Integer tripId;
    @Column(name="kind", nullable=false)
    private String kind;
    @Column(name="pickup_point", nullable=false)
    private String pickupPoint;
    @Column(name="courier_id", nullable=false)
    private Integer courierId;
    @Column(name="coordinator_id", nullable=false)
    private Integer coordinatorId;
    @Column(name="request_id", nullable=true)
    private Integer requestId;
    @Column(name="to_warehouse_id", nullable=true)
    private Integer toWarehouseId;
    @Column(name="status", nullable=false)
    private String status;
    @Column(name="result", nullable=true)
    private String result;
    @Column(name="created_at", nullable=false, insertable=false, updatable=false)
    private OffsetDateTime createdAt;
    @Column(name="updated_at", nullable=false, insertable=false, updatable=false)
    private OffsetDateTime updatedAt;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="courier_id", insertable=false, updatable=false)
    private ApplicationUser courierIdReference;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="coordinator_id", insertable=false, updatable=false)
    private ApplicationUser coordinatorIdReference;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=true)
    @JoinColumn(name="request_id", insertable=false, updatable=false)
    private ResourceRequest requestIdReference;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=true)
    @JoinColumn(name="to_warehouse_id", insertable=false, updatable=false)
    private Warehouse toWarehouseIdReference;
    public CourierTrip() {}
    public Integer getTripId() { return tripId; }
    public void setTripId(Integer value) { tripId=value; }
    public String getKind() { return kind; }
    public void setKind(String value) { kind=value; }
    public String getPickupPoint() { return pickupPoint; }
    public void setPickupPoint(String value) { pickupPoint=value; }
    public Integer getCourierId() { return courierId; }
    public void setCourierId(Integer value) { courierId=value; }
    public Integer getCoordinatorId() { return coordinatorId; }
    public void setCoordinatorId(Integer value) { coordinatorId=value; }
    public Integer getRequestId() { return requestId; }
    public void setRequestId(Integer value) { requestId=value; }
    public Integer getToWarehouseId() { return toWarehouseId; }
    public void setToWarehouseId(Integer value) { toWarehouseId=value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { status=value; }
    public String getResult() { return result; }
    public void setResult(String value) { result=value; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime value) { createdAt=value; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime value) { updatedAt=value; }
}


package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name="trip_item")
public class TripItem {
    @EmbeddedId
    private TripItemId id;
    @Column(name="planned_quantity", nullable=false, precision=12, scale=3)
    private BigDecimal plannedQuantity;
    @Column(name="actual_quantity", nullable=true, precision=12, scale=3)
    private BigDecimal actualQuantity;
    @Column(name="updated_at", nullable=false, insertable=false, updatable=false)
    private OffsetDateTime updatedAt;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="trip_id", insertable=false, updatable=false)
    private CourierTrip tripIdReference;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="resource_type_id", insertable=false, updatable=false)
    private ResourceType resourceTypeIdReference;
    public TripItem() {}
    public TripItemId getId() { return id; }
    public void setId(TripItemId value) { id=value; }
    public Integer getTripId() { return id.getTripId(); }
    public Integer getResourceTypeId() { return id.getResourceTypeId(); }
    public BigDecimal getPlannedQuantity() { return plannedQuantity; }
    public void setPlannedQuantity(BigDecimal value) { plannedQuantity=value; }
    public BigDecimal getActualQuantity() { return actualQuantity; }
    public void setActualQuantity(BigDecimal value) { actualQuantity=value; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime value) { updatedAt=value; }
}


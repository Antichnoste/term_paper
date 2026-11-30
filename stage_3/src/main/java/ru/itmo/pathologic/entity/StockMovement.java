package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name="stock_movement")
public class StockMovement {
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    @Column(name="movement_id", nullable=false)
    private Integer movementId;
    @Column(name="warehouse_id", nullable=false)
    private Integer warehouseId;
    @Column(name="trip_id", nullable=false)
    private Integer tripId;
    @Column(name="resource_type_id", nullable=false)
    private Integer resourceTypeId;
    @Column(name="operation", nullable=false)
    private String operation;
    @Column(name="quantity", nullable=false, precision=12, scale=3)
    private BigDecimal quantity;
    @Column(name="author_id", nullable=false)
    private Integer authorId;
    @Column(name="created_at", nullable=false, insertable=false, updatable=false)
    private OffsetDateTime createdAt;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="warehouse_id", insertable=false, updatable=false)
    private Warehouse warehouseIdReference;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="author_id", insertable=false, updatable=false)
    private ApplicationUser authorIdReference;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumns({
        @JoinColumn(name="trip_id",referencedColumnName="trip_id",insertable=false,updatable=false),
        @JoinColumn(name="resource_type_id",referencedColumnName="resource_type_id",insertable=false,updatable=false)
    })
    private TripItem tripItemReference;
    public StockMovement() {}
    public Integer getMovementId() { return movementId; }
    public void setMovementId(Integer value) { movementId=value; }
    public Integer getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Integer value) { warehouseId=value; }
    public Integer getTripId() { return tripId; }
    public void setTripId(Integer value) { tripId=value; }
    public Integer getResourceTypeId() { return resourceTypeId; }
    public void setResourceTypeId(Integer value) { resourceTypeId=value; }
    public String getOperation() { return operation; }
    public void setOperation(String value) { operation=value; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal value) { quantity=value; }
    public Integer getAuthorId() { return authorId; }
    public void setAuthorId(Integer value) { authorId=value; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime value) { createdAt=value; }
}


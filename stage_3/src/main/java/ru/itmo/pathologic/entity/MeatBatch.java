package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name="meat_batch")
public class MeatBatch {
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    @Column(name="batch_id", nullable=false)
    private Integer batchId;
    @Column(name="trip_id", nullable=false)
    private Integer tripId;
    @Column(name="resource_type_id", nullable=false)
    private Integer resourceTypeId;
    @Column(name="batch_number", nullable=false)
    private String batchNumber;
    @Column(name="quantity", nullable=false, precision=12, scale=3)
    private BigDecimal quantity;
    @Column(name="inspected_by", nullable=true)
    private Integer inspectedBy;
    @Column(name="inspection_status", nullable=true)
    private String inspectionStatus;
    @Column(name="conclusion", nullable=true)
    private String conclusion;
    @Column(name="updated_at", nullable=false, insertable=false, updatable=false)
    private OffsetDateTime updatedAt;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=true)
    @JoinColumn(name="inspected_by", insertable=false, updatable=false)
    private ApplicationUser inspectedByReference;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumns({
        @JoinColumn(name="trip_id",referencedColumnName="trip_id",insertable=false,updatable=false),
        @JoinColumn(name="resource_type_id",referencedColumnName="resource_type_id",insertable=false,updatable=false)
    })
    private TripItem tripItemReference;
    public MeatBatch() {}
    public Integer getBatchId() { return batchId; }
    public void setBatchId(Integer value) { batchId=value; }
    public Integer getTripId() { return tripId; }
    public void setTripId(Integer value) { tripId=value; }
    public Integer getResourceTypeId() { return resourceTypeId; }
    public void setResourceTypeId(Integer value) { resourceTypeId=value; }
    public String getBatchNumber() { return batchNumber; }
    public void setBatchNumber(String value) { batchNumber=value; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal value) { quantity=value; }
    public Integer getInspectedBy() { return inspectedBy; }
    public void setInspectedBy(Integer value) { inspectedBy=value; }
    public String getInspectionStatus() { return inspectionStatus; }
    public void setInspectionStatus(String value) { inspectionStatus=value; }
    public String getConclusion() { return conclusion; }
    public void setConclusion(String value) { conclusion=value; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime value) { updatedAt=value; }
}


package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name="quarantine_order")
public class QuarantineOrder {
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    @Column(name="order_id", nullable=false)
    private Integer orderId;
    @Column(name="district_id", nullable=false)
    private Integer districtId;
    @Column(name="status", nullable=false)
    private String status;
    @Column(name="updated_at", nullable=false, insertable=false, updatable=false)
    private OffsetDateTime updatedAt;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="district_id", insertable=false, updatable=false)
    private District districtIdReference;
    public QuarantineOrder() {}
    public Integer getOrderId() { return orderId; }
    public void setOrderId(Integer value) { orderId=value; }
    public Integer getDistrictId() { return districtId; }
    public void setDistrictId(Integer value) { districtId=value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { status=value; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime value) { updatedAt=value; }
}


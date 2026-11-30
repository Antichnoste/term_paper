package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name="resource_request")
public class ResourceRequest {
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    @Column(name="request_id", nullable=false)
    private Integer requestId;
    @Column(name="district_id", nullable=false)
    private Integer districtId;
    @Column(name="requester_id", nullable=false)
    private Integer requesterId;
    @Column(name="reason", nullable=false)
    private String reason;
    @Column(name="status", nullable=false)
    private String status;
    @Column(name="rejection_reason", nullable=true)
    private String rejectionReason;
    @Column(name="created_at", nullable=false, insertable=false, updatable=false)
    private OffsetDateTime createdAt;
    @Column(name="updated_at", nullable=false, insertable=false, updatable=false)
    private OffsetDateTime updatedAt;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="district_id", insertable=false, updatable=false)
    private District districtIdReference;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="requester_id", insertable=false, updatable=false)
    private ApplicationUser requesterIdReference;
    public ResourceRequest() {}
    public Integer getRequestId() { return requestId; }
    public void setRequestId(Integer value) { requestId=value; }
    public Integer getDistrictId() { return districtId; }
    public void setDistrictId(Integer value) { districtId=value; }
    public Integer getRequesterId() { return requesterId; }
    public void setRequesterId(Integer value) { requesterId=value; }
    public String getReason() { return reason; }
    public void setReason(String value) { reason=value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { status=value; }
    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String value) { rejectionReason=value; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime value) { createdAt=value; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime value) { updatedAt=value; }
}


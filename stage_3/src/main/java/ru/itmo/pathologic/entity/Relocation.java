package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name="relocation")
public class Relocation {
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    @Column(name="relocation_id", nullable=false)
    private Integer relocationId;
    @Column(name="resident_id", nullable=false)
    private Integer residentId;
    @Column(name="from_district_id", nullable=false)
    private Integer fromDistrictId;
    @Column(name="to_district_id", nullable=false)
    private Integer toDistrictId;
    @Column(name="coordinator_id", nullable=false)
    private Integer coordinatorId;
    @Column(name="reason", nullable=false)
    private String reason;
    @Column(name="status", nullable=false)
    private String status;
    @Column(name="result_reason", nullable=true)
    private String resultReason;
    @Column(name="updated_at", nullable=false, insertable=false, updatable=false)
    private OffsetDateTime updatedAt;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="resident_id", insertable=false, updatable=false)
    private ApplicationUser residentIdReference;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="from_district_id", insertable=false, updatable=false)
    private District fromDistrictIdReference;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="to_district_id", insertable=false, updatable=false)
    private District toDistrictIdReference;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="coordinator_id", insertable=false, updatable=false)
    private ApplicationUser coordinatorIdReference;
    public Relocation() {}
    public Integer getRelocationId() { return relocationId; }
    public void setRelocationId(Integer value) { relocationId=value; }
    public Integer getResidentId() { return residentId; }
    public void setResidentId(Integer value) { residentId=value; }
    public Integer getFromDistrictId() { return fromDistrictId; }
    public void setFromDistrictId(Integer value) { fromDistrictId=value; }
    public Integer getToDistrictId() { return toDistrictId; }
    public void setToDistrictId(Integer value) { toDistrictId=value; }
    public Integer getCoordinatorId() { return coordinatorId; }
    public void setCoordinatorId(Integer value) { coordinatorId=value; }
    public String getReason() { return reason; }
    public void setReason(String value) { reason=value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { status=value; }
    public String getResultReason() { return resultReason; }
    public void setResultReason(String value) { resultReason=value; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime value) { updatedAt=value; }
}


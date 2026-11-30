package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name="expedition")
public class Expedition {
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    @Column(name="expedition_id", nullable=false)
    private Integer expeditionId;
    @Column(name="district_id", nullable=false)
    private Integer districtId;
    @Column(name="coordinator_id", nullable=false)
    private Integer coordinatorId;
    @Column(name="responsible_id", nullable=false)
    private Integer responsibleId;
    @Column(name="goal", nullable=false)
    private String goal;
    @Column(name="status", nullable=false)
    private String status;
    @Column(name="report", nullable=true)
    private String report;
    @Column(name="updated_at", nullable=false, insertable=false, updatable=false)
    private OffsetDateTime updatedAt;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="district_id", insertable=false, updatable=false)
    private District districtIdReference;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="coordinator_id", insertable=false, updatable=false)
    private ApplicationUser coordinatorIdReference;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="responsible_id", insertable=false, updatable=false)
    private ApplicationUser responsibleIdReference;
    public Expedition() {}
    public Integer getExpeditionId() { return expeditionId; }
    public void setExpeditionId(Integer value) { expeditionId=value; }
    public Integer getDistrictId() { return districtId; }
    public void setDistrictId(Integer value) { districtId=value; }
    public Integer getCoordinatorId() { return coordinatorId; }
    public void setCoordinatorId(Integer value) { coordinatorId=value; }
    public Integer getResponsibleId() { return responsibleId; }
    public void setResponsibleId(Integer value) { responsibleId=value; }
    public String getGoal() { return goal; }
    public void setGoal(String value) { goal=value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { status=value; }
    public String getReport() { return report; }
    public void setReport(String value) { report=value; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime value) { updatedAt=value; }
}


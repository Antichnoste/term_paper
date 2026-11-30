package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name="assessment")
public class Assessment {
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    @Column(name="assessment_id", nullable=false)
    private Integer assessmentId;
    @Column(name="district_id", nullable=false)
    private Integer districtId;
    @Column(name="doctor_id", nullable=false)
    private Integer doctorId;
    @Column(name="state", nullable=false)
    private String state;
    @Column(name="recommendation", nullable=false)
    private String recommendation;
    @Column(name="reason", nullable=false)
    private String reason;
    @Column(name="created_at", nullable=false, insertable=false, updatable=false)
    private OffsetDateTime createdAt;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="district_id", insertable=false, updatable=false)
    private District districtIdReference;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="doctor_id", insertable=false, updatable=false)
    private ApplicationUser doctorIdReference;
    public Assessment() {}
    public Integer getAssessmentId() { return assessmentId; }
    public void setAssessmentId(Integer value) { assessmentId=value; }
    public Integer getDistrictId() { return districtId; }
    public void setDistrictId(Integer value) { districtId=value; }
    public Integer getDoctorId() { return doctorId; }
    public void setDoctorId(Integer value) { doctorId=value; }
    public String getState() { return state; }
    public void setState(String value) { state=value; }
    public String getRecommendation() { return recommendation; }
    public void setRecommendation(String value) { recommendation=value; }
    public String getReason() { return reason; }
    public void setReason(String value) { reason=value; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime value) { createdAt=value; }
}


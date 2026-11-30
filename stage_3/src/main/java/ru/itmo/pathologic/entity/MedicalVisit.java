package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name="medical_visit")
public class MedicalVisit {
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    @Column(name="visit_id", nullable=false)
    private Integer visitId;
    @Column(name="patient_id", nullable=false)
    private Integer patientId;
    @Column(name="doctor_id", nullable=false)
    private Integer doctorId;
    @Column(name="scheduled_at", nullable=false)
    private OffsetDateTime scheduledAt;
    @Column(name="status", nullable=false)
    private String status;
    @Column(name="symptoms", nullable=true)
    private String symptoms;
    @Column(name="health_state", nullable=true)
    private String healthState;
    @Column(name="prescription", nullable=true)
    private String prescription;
    @Column(name="examined_at", nullable=true)
    private OffsetDateTime examinedAt;
    @Column(name="updated_at", nullable=false, insertable=false, updatable=false)
    private OffsetDateTime updatedAt;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="patient_id", insertable=false, updatable=false)
    private ApplicationUser patientIdReference;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="doctor_id", insertable=false, updatable=false)
    private ApplicationUser doctorIdReference;
    public MedicalVisit() {}
    public Integer getVisitId() { return visitId; }
    public void setVisitId(Integer value) { visitId=value; }
    public Integer getPatientId() { return patientId; }
    public void setPatientId(Integer value) { patientId=value; }
    public Integer getDoctorId() { return doctorId; }
    public void setDoctorId(Integer value) { doctorId=value; }
    public OffsetDateTime getScheduledAt() { return scheduledAt; }
    public void setScheduledAt(OffsetDateTime value) { scheduledAt=value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { status=value; }
    public String getSymptoms() { return symptoms; }
    public void setSymptoms(String value) { symptoms=value; }
    public String getHealthState() { return healthState; }
    public void setHealthState(String value) { healthState=value; }
    public String getPrescription() { return prescription; }
    public void setPrescription(String value) { prescription=value; }
    public OffsetDateTime getExaminedAt() { return examinedAt; }
    public void setExaminedAt(OffsetDateTime value) { examinedAt=value; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime value) { updatedAt=value; }
}


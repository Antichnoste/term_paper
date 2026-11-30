package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name="experiment")
public class Experiment {
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    @Column(name="experiment_id", nullable=false)
    private Integer experimentId;
    @Column(name="sample_id", nullable=false)
    private Integer sampleId;
    @Column(name="doctor_id", nullable=false)
    private Integer doctorId;
    @Column(name="goal", nullable=false)
    private String goal;
    @Column(name="result", nullable=true)
    private String result;
    @Column(name="conclusion", nullable=true)
    private String conclusion;
    @Column(name="updated_at", nullable=false, insertable=false, updatable=false)
    private OffsetDateTime updatedAt;
    @JsonIgnore
    @OneToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="sample_id", insertable=false, updatable=false)
    private Sample sampleIdReference;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="doctor_id", insertable=false, updatable=false)
    private ApplicationUser doctorIdReference;
    public Experiment() {}
    public Integer getExperimentId() { return experimentId; }
    public void setExperimentId(Integer value) { experimentId=value; }
    public Integer getSampleId() { return sampleId; }
    public void setSampleId(Integer value) { sampleId=value; }
    public Integer getDoctorId() { return doctorId; }
    public void setDoctorId(Integer value) { doctorId=value; }
    public String getGoal() { return goal; }
    public void setGoal(String value) { goal=value; }
    public String getResult() { return result; }
    public void setResult(String value) { result=value; }
    public String getConclusion() { return conclusion; }
    public void setConclusion(String value) { conclusion=value; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime value) { updatedAt=value; }
}


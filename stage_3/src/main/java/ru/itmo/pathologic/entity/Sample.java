package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name="sample")
public class Sample {
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    @Column(name="sample_id", nullable=false)
    private Integer sampleId;
    @Column(name="expedition_id", nullable=false)
    private Integer expeditionId;
    @Column(name="label", nullable=false)
    private String label;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="expedition_id", insertable=false, updatable=false)
    private Expedition expeditionIdReference;
    public Sample() {}
    public Integer getSampleId() { return sampleId; }
    public void setSampleId(Integer value) { sampleId=value; }
    public Integer getExpeditionId() { return expeditionId; }
    public void setExpeditionId(Integer value) { expeditionId=value; }
    public String getLabel() { return label; }
    public void setLabel(String value) { label=value; }
}


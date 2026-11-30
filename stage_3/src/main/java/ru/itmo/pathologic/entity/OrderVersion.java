package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name="order_version")
public class OrderVersion {
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    @Column(name="version_id", nullable=false)
    private Integer versionId;
    @Column(name="order_id", nullable=false)
    private Integer orderId;
    @Column(name="number", nullable=false)
    private Integer number;
    @Column(name="assessment_id", nullable=false)
    private Integer assessmentId;
    @Column(name="author_id", nullable=false)
    private Integer authorId;
    @Column(name="action", nullable=false)
    private String action;
    @Column(name="restrictions", nullable=false)
    private String restrictions;
    @Column(name="reason", nullable=false)
    private String reason;
    @Column(name="created_at", nullable=false, insertable=false, updatable=false)
    private OffsetDateTime createdAt;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="order_id", insertable=false, updatable=false)
    private QuarantineOrder orderIdReference;
    @JsonIgnore
    @OneToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="assessment_id", insertable=false, updatable=false)
    private Assessment assessmentIdReference;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="author_id", insertable=false, updatable=false)
    private ApplicationUser authorIdReference;
    public OrderVersion() {}
    public Integer getVersionId() { return versionId; }
    public void setVersionId(Integer value) { versionId=value; }
    public Integer getOrderId() { return orderId; }
    public void setOrderId(Integer value) { orderId=value; }
    public Integer getNumber() { return number; }
    public void setNumber(Integer value) { number=value; }
    public Integer getAssessmentId() { return assessmentId; }
    public void setAssessmentId(Integer value) { assessmentId=value; }
    public Integer getAuthorId() { return authorId; }
    public void setAuthorId(Integer value) { authorId=value; }
    public String getAction() { return action; }
    public void setAction(String value) { action=value; }
    public String getRestrictions() { return restrictions; }
    public void setRestrictions(String value) { restrictions=value; }
    public String getReason() { return reason; }
    public void setReason(String value) { reason=value; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime value) { createdAt=value; }
}


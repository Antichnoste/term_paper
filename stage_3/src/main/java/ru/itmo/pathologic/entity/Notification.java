package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name="notification")
public class Notification {
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    @Column(name="notification_id", nullable=false)
    private Integer notificationId;
    @Column(name="user_id", nullable=false)
    private Integer userId;
    @Column(name="version_id", nullable=true)
    private Integer versionId;
    @Column(name="visit_id", nullable=true)
    private Integer visitId;
    @Column(name="message", nullable=false)
    private String message;
    @Column(name="created_at", nullable=false, insertable=false, updatable=false)
    private OffsetDateTime createdAt;
    @Column(name="read_at", nullable=true)
    private OffsetDateTime readAt;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="user_id", insertable=false, updatable=false)
    private ApplicationUser userIdReference;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=true)
    @JoinColumn(name="version_id", insertable=false, updatable=false)
    private OrderVersion versionIdReference;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=true)
    @JoinColumn(name="visit_id", insertable=false, updatable=false)
    private MedicalVisit visitIdReference;
    public Notification() {}
    public Integer getNotificationId() { return notificationId; }
    public void setNotificationId(Integer value) { notificationId=value; }
    public Integer getUserId() { return userId; }
    public void setUserId(Integer value) { userId=value; }
    public Integer getVersionId() { return versionId; }
    public void setVersionId(Integer value) { versionId=value; }
    public Integer getVisitId() { return visitId; }
    public void setVisitId(Integer value) { visitId=value; }
    public String getMessage() { return message; }
    public void setMessage(String value) { message=value; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime value) { createdAt=value; }
    public OffsetDateTime getReadAt() { return readAt; }
    public void setReadAt(OffsetDateTime value) { readAt=value; }
}


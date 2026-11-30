package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name="audit_log")
public class AuditLog {
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    @Column(name="log_id", nullable=false)
    private Integer logId;
    @Column(name="user_id", nullable=false)
    private Integer userId;
    @Column(name="table_name", nullable=false)
    private String tableName;
    @Column(name="operation", nullable=false)
    private String operation;
    @Column(name="record_key", nullable=false)
    private String recordKey;
    @Column(name="created_at", nullable=false, insertable=false, updatable=false)
    private OffsetDateTime createdAt;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="user_id", insertable=false, updatable=false)
    private ApplicationUser userIdReference;
    public AuditLog() {}
    public Integer getLogId() { return logId; }
    public void setLogId(Integer value) { logId=value; }
    public Integer getUserId() { return userId; }
    public void setUserId(Integer value) { userId=value; }
    public String getTableName() { return tableName; }
    public void setTableName(String value) { tableName=value; }
    public String getOperation() { return operation; }
    public void setOperation(String value) { operation=value; }
    public String getRecordKey() { return recordKey; }
    public void setRecordKey(String value) { recordKey=value; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime value) { createdAt=value; }
}


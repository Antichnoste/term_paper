package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

@Entity
@Table(name = "pathologic_meat_batch")
@Getter
@Setter
public class MeatBatch {
    @Transient
    private AuditLog lastAction;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer batchId;
    private Integer tripId;
    private Integer resourceTypeId;
    private String batchNumber;

    @Column(precision = 12, scale = 3)
    private BigDecimal quantity;
    private Integer inspectedBy;
    private String inspectionStatus;
    private String conclusion;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    private OffsetDateTime updatedAt;
}

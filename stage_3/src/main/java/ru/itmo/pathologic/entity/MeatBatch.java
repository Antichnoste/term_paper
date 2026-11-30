package ru.itmo.pathologic.entity;

import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Getter;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.math.BigDecimal;

/**
 * Мясная партия фактического груза. NULL в inspectionStatus означает, что врач еще не вынес
 * решение.
 */
@Entity
@Table(name = "meat_batch")
@Getter
@Setter
@NoArgsConstructor
public class MeatBatch {
    // Идентификатор выдает последовательность serial в PostgreSQL.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "batch_id", nullable = false)
    private Integer batchId;

    @Column(name = "trip_id", nullable = false)
    private Integer tripId;

    @Column(name = "resource_type_id", nullable = false)
    private Integer resourceTypeId;

    @Column(name = "batch_number", nullable = false)
    private String batchNumber;

    @Column(name = "quantity", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantity;

    @Column(name = "inspected_by", nullable = true)
    private Integer inspectedBy;

    @Column(name = "inspection_status", nullable = true)
    private String inspectionStatus;

    @Column(name = "conclusion", nullable = true)
    private String conclusion;

    // Поле обновляет триггер БД, поэтому JPA не включает его в INSERT и UPDATE.
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime updatedAt;

}

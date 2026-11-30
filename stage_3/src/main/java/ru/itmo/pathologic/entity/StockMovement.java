package ru.itmo.pathologic.entity;

import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Getter;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.math.BigDecimal;

/**
 * Неизменяемое складское движение. Остаток вычисляется представлением stock, а не хранится в
 * сущности.
 */
@Entity
@Table(name = "stock_movement")
@Getter
@Setter
@NoArgsConstructor
public class StockMovement {
    // Идентификатор выдает последовательность serial в PostgreSQL.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "movement_id", nullable = false)
    private Integer movementId;

    @Column(name = "warehouse_id", nullable = false)
    private Integer warehouseId;

    @Column(name = "trip_id", nullable = false)
    private Integer tripId;

    @Column(name = "resource_type_id", nullable = false)
    private Integer resourceTypeId;

    @Column(name = "operation", nullable = false)
    private String operation;

    @Column(name = "quantity", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantity;

    @Column(name = "author_id", nullable = false)
    private Integer authorId;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;

}

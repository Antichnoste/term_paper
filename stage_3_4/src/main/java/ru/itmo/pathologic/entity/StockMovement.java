package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Generated;

@Entity
@Table(name = "pathologic_stock_movement")
@Getter
@Setter
public class StockMovement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer movementId;
    private Integer warehouseId;
    private Integer tripId;
    private Integer resourceTypeId;
    private String operation;

    @Column(precision = 12, scale = 3)
    private BigDecimal quantity;
    private Integer authorId;

    @Generated
    private OffsetDateTime createdAt;
}

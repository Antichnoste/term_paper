package ru.itmo.pathologic.entity;

import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Getter;
import jakarta.persistence.*;
import java.time.OffsetDateTime;

/** Карантинный приказ района. Текущие ограничения находятся в последней версии приказа. */
@Entity
@Table(name = "quarantine_order")
@Getter
@Setter
@NoArgsConstructor
public class QuarantineOrder {
    // Идентификатор выдает последовательность serial в PostgreSQL.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_id", nullable = false)
    private Integer orderId;

    @Column(name = "district_id", nullable = false)
    private Integer districtId;

    @Column(name = "status", nullable = false)
    private String status;

    // Поле обновляет триггер БД, поэтому JPA не включает его в INSERT и UPDATE.
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime updatedAt;

}

package ru.itmo.pathologic.entity;

import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Getter;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.math.BigDecimal;

/** Позиция груза. Фактическое количество неизвестно до возвращения курьера и может быть нулевым. */
@Entity
@Table(name = "trip_item")
@Getter
@Setter
@NoArgsConstructor
public class TripItem {
    @EmbeddedId private TripItemId id;

    @Column(name = "planned_quantity", nullable = false, precision = 12, scale = 3)
    private BigDecimal plannedQuantity;

    @Column(name = "actual_quantity", nullable = true, precision = 12, scale = 3)
    private BigDecimal actualQuantity;

    // Поле обновляет триггер БД, поэтому JPA не включает его в INSERT и UPDATE.
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime updatedAt;

    public Integer getTripId() {
        return id.getTripId();
    }

    public Integer getResourceTypeId() {
        return id.getResourceTypeId();
    }

}

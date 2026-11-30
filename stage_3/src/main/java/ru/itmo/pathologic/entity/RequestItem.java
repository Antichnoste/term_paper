package ru.itmo.pathologic.entity;

import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Getter;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.math.BigDecimal;

/** Позиция заявки. Пара идентификаторов заявки и ресурса образует составной ключ. */
@Entity
@Table(name = "request_item")
@Getter
@Setter
@NoArgsConstructor
public class RequestItem {
    @EmbeddedId private RequestItemId id;

    @Column(name = "quantity", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantity;

    public Integer getRequestId() {
        return id.getRequestId();
    }

    public Integer getResourceTypeId() {
        return id.getResourceTypeId();
    }

}

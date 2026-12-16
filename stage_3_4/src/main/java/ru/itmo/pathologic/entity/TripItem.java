package ru.itmo.pathologic.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

@Entity
@Table(name = "pathologic_trip_item")
@Getter
@Setter
public class TripItem {
    @JsonIgnore
    @EmbeddedId
    private TripItemId id;

    @Column(precision = 12, scale = 3)
    private BigDecimal plannedQuantity;

    @Column(precision = 12, scale = 3)
    private BigDecimal actualQuantity;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    private OffsetDateTime updatedAt;

    public Integer getTripId() {
        return id.getTripId();
    }

    public Integer getResourceTypeId() {
        return id.getResourceTypeId();
    }
}

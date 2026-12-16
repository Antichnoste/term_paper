package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

@Entity
@Table(name = "pathologic_courier_trip")
@Getter
@Setter
public class CourierTrip {
    @Transient
    private AuditLog lastAction;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer tripId;
    private String kind;
    private String pickupPoint;
    private Integer courierId;
    private Integer coordinatorId;
    private Integer requestId;
    private Integer toWarehouseId;
    private String status;
    private String result;

    @Generated
    private OffsetDateTime createdAt;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    private OffsetDateTime updatedAt;
}

package ru.itmo.pathologic.entity;

import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Getter;
import jakarta.persistence.*;
import java.time.OffsetDateTime;

/** Задание курьера. Для доставки в район обязательны заявка и конкретный склад назначения. */
@Entity
@Table(name = "courier_trip")
@Getter
@Setter
@NoArgsConstructor
public class CourierTrip {
    // Идентификатор выдает последовательность serial в PostgreSQL.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "trip_id", nullable = false)
    private Integer tripId;

    @Column(name = "kind", nullable = false)
    private String kind;

    @Column(name = "pickup_point", nullable = false)
    private String pickupPoint;

    @Column(name = "courier_id", nullable = false)
    private Integer courierId;

    @Column(name = "coordinator_id", nullable = false)
    private Integer coordinatorId;

    @Column(name = "request_id", nullable = true)
    private Integer requestId;

    @Column(name = "to_warehouse_id", nullable = true)
    private Integer toWarehouseId;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "result", nullable = true)
    private String result;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    // Поле обновляет триггер БД, поэтому JPA не включает его в INSERT и UPDATE.
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime updatedAt;

}

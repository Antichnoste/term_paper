package ru.itmo.pathologic.entity;

import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Getter;
import jakarta.persistence.*;
import java.time.OffsetDateTime;

/** Заявка района. Позиции хранятся отдельно, а статусы связывают заявку с доставкой. */
@Entity
@Table(name = "resource_request")
@Getter
@Setter
@NoArgsConstructor
public class ResourceRequest {
    // Идентификатор выдает последовательность serial в PostgreSQL.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "request_id", nullable = false)
    private Integer requestId;

    @Column(name = "district_id", nullable = false)
    private Integer districtId;

    @Column(name = "requester_id", nullable = false)
    private Integer requesterId;

    @Column(name = "reason", nullable = false)
    private String reason;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "rejection_reason", nullable = true)
    private String rejectionReason;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    // Поле обновляет триггер БД, поэтому JPA не включает его в INSERT и UPDATE.
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime updatedAt;

}

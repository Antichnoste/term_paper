package ru.itmo.pathologic.entity;

import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Getter;
import jakarta.persistence.*;
import java.time.OffsetDateTime;

/** Неизменяемая версия приказа с основанием врача, автором и текстом ограничений. */
@Entity
@Table(name = "order_version")
@Getter
@Setter
@NoArgsConstructor
public class OrderVersion {
    // Идентификатор выдает последовательность serial в PostgreSQL.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "version_id", nullable = false)
    private Integer versionId;

    @Column(name = "order_id", nullable = false)
    private Integer orderId;

    @Column(name = "number", nullable = false)
    private Integer number;

    @Column(name = "assessment_id", nullable = false)
    private Integer assessmentId;

    @Column(name = "author_id", nullable = false)
    private Integer authorId;

    @Column(name = "action", nullable = false)
    private String action;

    @Column(name = "restrictions", nullable = false)
    private String restrictions;

    @Column(name = "reason", nullable = false)
    private String reason;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;

}

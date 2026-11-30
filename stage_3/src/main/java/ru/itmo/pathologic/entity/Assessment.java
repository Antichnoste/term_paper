package ru.itmo.pathologic.entity;

import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Getter;
import jakarta.persistence.*;
import java.time.OffsetDateTime;

/** Неизменяемая оценка района врачом. Приказ должен опираться на последнюю оценку. */
@Entity
@Table(name = "assessment")
@Getter
@Setter
@NoArgsConstructor
public class Assessment {
    // Идентификатор выдает последовательность serial в PostgreSQL.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "assessment_id", nullable = false)
    private Integer assessmentId;

    @Column(name = "district_id", nullable = false)
    private Integer districtId;

    @Column(name = "doctor_id", nullable = false)
    private Integer doctorId;

    @Column(name = "state", nullable = false)
    private String state;

    @Column(name = "recommendation", nullable = false)
    private String recommendation;

    @Column(name = "reason", nullable = false)
    private String reason;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;

}

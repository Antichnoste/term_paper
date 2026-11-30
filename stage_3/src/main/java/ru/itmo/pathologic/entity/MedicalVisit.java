package ru.itmo.pathologic.entity;

import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Getter;
import jakarta.persistence.*;
import java.time.OffsetDateTime;

/** Запись на прием и результат осмотра. Завершенный осмотр защищен от изменения триггером БД. */
@Entity
@Table(name = "medical_visit")
@Getter
@Setter
@NoArgsConstructor
public class MedicalVisit {
    // Идентификатор выдает последовательность serial в PostgreSQL.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "visit_id", nullable = false)
    private Integer visitId;

    @Column(name = "patient_id", nullable = false)
    private Integer patientId;

    @Column(name = "doctor_id", nullable = false)
    private Integer doctorId;

    @Column(name = "scheduled_at", nullable = false)
    private OffsetDateTime scheduledAt;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "symptoms", nullable = true)
    private String symptoms;

    @Column(name = "health_state", nullable = true)
    private String healthState;

    @Column(name = "prescription", nullable = true)
    private String prescription;

    @Column(name = "examined_at", nullable = true)
    private OffsetDateTime examinedAt;

    // Поле обновляет триггер БД, поэтому JPA не включает его в INSERT и UPDATE.
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime updatedAt;

}

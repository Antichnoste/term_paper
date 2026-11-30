package ru.itmo.pathologic.entity;

import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Getter;
import jakarta.persistence.*;
import java.time.OffsetDateTime;

/** Исследование образца. До завершения результат отсутствует, после завершения он неизменяем. */
@Entity
@Table(name = "experiment")
@Getter
@Setter
@NoArgsConstructor
public class Experiment {
    // Идентификатор выдает последовательность serial в PostgreSQL.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "experiment_id", nullable = false)
    private Integer experimentId;

    @Column(name = "sample_id", nullable = false)
    private Integer sampleId;

    @Column(name = "doctor_id", nullable = false)
    private Integer doctorId;

    @Column(name = "goal", nullable = false)
    private String goal;

    @Column(name = "result", nullable = true)
    private String result;

    @Column(name = "conclusion", nullable = true)
    private String conclusion;

    // Поле обновляет триггер БД, поэтому JPA не включает его в INSERT и UPDATE.
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime updatedAt;

}

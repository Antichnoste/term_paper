package ru.itmo.pathologic.entity;

import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Getter;
import jakarta.persistence.*;
import java.time.OffsetDateTime;

/** Неизменяемый образец завершенной экспедиции; для него допустим только один эксперимент. */
@Entity
@Table(name = "sample")
@Getter
@Setter
@NoArgsConstructor
public class Sample {
    // Идентификатор выдает последовательность serial в PostgreSQL.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "sample_id", nullable = false)
    private Integer sampleId;

    @Column(name = "expedition_id", nullable = false)
    private Integer expeditionId;

    @Column(name = "label", nullable = false)
    private String label;

}

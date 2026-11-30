package ru.itmo.pathologic.entity;

import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Getter;
import jakarta.persistence.*;
import java.time.OffsetDateTime;

/** Экспедиция с ответственным и отчетом. Образцы появляются при завершении через процедуру БД. */
@Entity
@Table(name = "expedition")
@Getter
@Setter
@NoArgsConstructor
public class Expedition {
    // Идентификатор выдает последовательность serial в PostgreSQL.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "expedition_id", nullable = false)
    private Integer expeditionId;

    @Column(name = "district_id", nullable = false)
    private Integer districtId;

    @Column(name = "coordinator_id", nullable = false)
    private Integer coordinatorId;

    @Column(name = "responsible_id", nullable = false)
    private Integer responsibleId;

    @Column(name = "goal", nullable = false)
    private String goal;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "report", nullable = true)
    private String report;

    // Поле обновляет триггер БД, поэтому JPA не включает его в INSERT и UPDATE.
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime updatedAt;

}

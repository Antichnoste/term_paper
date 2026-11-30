package ru.itmo.pathologic.entity;

import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Getter;
import jakarta.persistence.*;
import java.time.OffsetDateTime;

/** Заявка на переселение. Район пользователя меняется только после проверок процедуры БД. */
@Entity
@Table(name = "relocation")
@Getter
@Setter
@NoArgsConstructor
public class Relocation {
    // Идентификатор выдает последовательность serial в PostgreSQL.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "relocation_id", nullable = false)
    private Integer relocationId;

    @Column(name = "resident_id", nullable = false)
    private Integer residentId;

    @Column(name = "from_district_id", nullable = false)
    private Integer fromDistrictId;

    @Column(name = "to_district_id", nullable = false)
    private Integer toDistrictId;

    @Column(name = "coordinator_id", nullable = false)
    private Integer coordinatorId;

    @Column(name = "reason", nullable = false)
    private String reason;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "result_reason", nullable = true)
    private String resultReason;

    // Поле обновляет триггер БД, поэтому JPA не включает его в INSERT и UPDATE.
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime updatedAt;

}

package ru.itmo.pathologic.entity;

import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Getter;
import jakarta.persistence.*;
import java.time.OffsetDateTime;

/** Район города; используется как общий справочник для жителей, складов и карантина. */
@Entity
@Table(name = "district")
@Getter
@Setter
@NoArgsConstructor
public class District {
    // Идентификатор выдает последовательность serial в PostgreSQL.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "district_id", nullable = false)
    private Integer districtId;

    @Column(name = "name", nullable = false)
    private String name;

}

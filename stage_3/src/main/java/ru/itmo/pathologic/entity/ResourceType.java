package ru.itmo.pathologic.entity;

import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Getter;
import jakarta.persistence.*;
import java.time.OffsetDateTime;

/** Вид ресурса и единица измерения; признак мяса включает дополнительную проверку партий. */
@Entity
@Table(name = "resource_type")
@Getter
@Setter
@NoArgsConstructor
public class ResourceType {
    // Идентификатор выдает последовательность serial в PostgreSQL.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "resource_type_id", nullable = false)
    private Integer resourceTypeId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "unit", nullable = false)
    private String unit;

    @Column(name = "is_meat", nullable = false)
    private Boolean isMeat;

}

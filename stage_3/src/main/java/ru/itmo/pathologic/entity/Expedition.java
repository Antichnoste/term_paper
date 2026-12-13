package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

@Entity
@Table(name = "pathologic_expedition")
@Getter
@Setter
public class Expedition {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer expeditionId;
    private Integer districtId;
    private Integer requesterId;
    private Integer coordinatorId;
    private Integer responsibleId;
    private String goal;
    private String status;
    private String report;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    private OffsetDateTime updatedAt;
}

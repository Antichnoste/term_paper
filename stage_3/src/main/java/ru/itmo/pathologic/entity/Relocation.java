package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

@Entity
@Table(name = "pathologic_relocation")
@Getter
@Setter
public class Relocation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer relocationId;
    private Integer residentId;
    private Integer fromDistrictId;
    private Integer toDistrictId;
    private Integer coordinatorId;
    private String reason;
    private String status;
    private String resultReason;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    private OffsetDateTime updatedAt;
}

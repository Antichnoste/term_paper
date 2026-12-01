package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Generated;

@Entity
@Table(name = "pathologic_assessment")
@Getter
@Setter
public class Assessment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer assessmentId;
    private Integer districtId;
    private Integer doctorId;
    private String state;
    private String recommendation;
    private String reason;

    @Generated
    private OffsetDateTime createdAt;
}

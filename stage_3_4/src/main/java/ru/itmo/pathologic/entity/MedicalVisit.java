package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

@Entity
@Table(name = "pathologic_medical_visit")
@Getter
@Setter
public class MedicalVisit {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer visitId;
    private Integer patientId;
    private Integer doctorId;
    private OffsetDateTime scheduledAt;
    private String status;
    private String symptoms;
    private String healthState;
    private String prescription;
    private OffsetDateTime examinedAt;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    private OffsetDateTime updatedAt;
}

package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Generated;

@Entity
@Table(name = "pathologic_notification")
@Getter
@Setter
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer notificationId;
    private Integer userId;
    private Integer versionId;
    private Integer visitId;
    private String message;

    @Generated
    private OffsetDateTime createdAt;
    private OffsetDateTime readAt;
}

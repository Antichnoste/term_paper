package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Generated;

@Entity
@Table(name = "pathologic_order_version")
@Getter
@Setter
public class OrderVersion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer versionId;
    private Integer orderId;
    private Integer number;
    private Integer assessmentId;
    private Integer authorId;
    private String action;
    private String restrictions;
    private String reason;

    @Generated
    private OffsetDateTime createdAt;
}

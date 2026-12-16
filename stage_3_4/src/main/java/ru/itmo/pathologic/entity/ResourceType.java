package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "pathologic_resource_type")
@Getter
@Setter
public class ResourceType {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer resourceTypeId;
    private String name;
    private String unit;
    private Boolean isMeat;
}

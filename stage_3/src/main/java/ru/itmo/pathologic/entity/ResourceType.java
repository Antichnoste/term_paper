package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name="resource_type")
public class ResourceType {
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    @Column(name="resource_type_id", nullable=false)
    private Integer resourceTypeId;
    @Column(name="name", nullable=false)
    private String name;
    @Column(name="unit", nullable=false)
    private String unit;
    @Column(name="is_meat", nullable=false)
    private Boolean isMeat;
    public ResourceType() {}
    public Integer getResourceTypeId() { return resourceTypeId; }
    public void setResourceTypeId(Integer value) { resourceTypeId=value; }
    public String getName() { return name; }
    public void setName(String value) { name=value; }
    public String getUnit() { return unit; }
    public void setUnit(String value) { unit=value; }
    public Boolean getIsMeat() { return isMeat; }
    public void setIsMeat(Boolean value) { isMeat=value; }
}


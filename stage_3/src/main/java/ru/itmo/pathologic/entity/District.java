package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name="district")
public class District {
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    @Column(name="district_id", nullable=false)
    private Integer districtId;
    @Column(name="name", nullable=false)
    private String name;
    public District() {}
    public Integer getDistrictId() { return districtId; }
    public void setDistrictId(Integer value) { districtId=value; }
    public String getName() { return name; }
    public void setName(String value) { name=value; }
}


package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name="warehouse")
public class Warehouse {
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    @Column(name="warehouse_id", nullable=false)
    private Integer warehouseId;
    @Column(name="name", nullable=false)
    private String name;
    @Column(name="district_id", nullable=false)
    private Integer districtId;
    @Column(name="is_central", nullable=false)
    private Boolean isCentral;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="district_id", insertable=false, updatable=false)
    private District districtIdReference;
    public Warehouse() {}
    public Integer getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Integer value) { warehouseId=value; }
    public String getName() { return name; }
    public void setName(String value) { name=value; }
    public Integer getDistrictId() { return districtId; }
    public void setDistrictId(Integer value) { districtId=value; }
    public Boolean getIsCentral() { return isCentral; }
    public void setIsCentral(Boolean value) { isCentral=value; }
}


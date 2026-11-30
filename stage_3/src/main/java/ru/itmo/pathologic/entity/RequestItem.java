package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name="request_item")
public class RequestItem {
    @EmbeddedId
    private RequestItemId id;
    @Column(name="quantity", nullable=false, precision=12, scale=3)
    private BigDecimal quantity;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="request_id", insertable=false, updatable=false)
    private ResourceRequest requestIdReference;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="resource_type_id", insertable=false, updatable=false)
    private ResourceType resourceTypeIdReference;
    public RequestItem() {}
    public RequestItemId getId() { return id; }
    public void setId(RequestItemId value) { id=value; }
    public Integer getRequestId() { return id.getRequestId(); }
    public Integer getResourceTypeId() { return id.getResourceTypeId(); }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal value) { quantity=value; }
}


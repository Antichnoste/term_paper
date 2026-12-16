package ru.itmo.pathologic.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "pathologic_request_item")
@Getter
@Setter
public class RequestItem {
    @JsonIgnore
    @EmbeddedId
    private RequestItemId id;

    @Column(precision = 12, scale = 3)
    private BigDecimal quantity;

    public Integer getRequestId() {
        return id.getRequestId();
    }

    public Integer getResourceTypeId() {
        return id.getResourceTypeId();
    }
}

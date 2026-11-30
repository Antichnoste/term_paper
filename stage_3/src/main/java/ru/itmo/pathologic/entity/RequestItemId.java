package ru.itmo.pathologic.entity;

import lombok.EqualsAndHashCode;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Getter;
import jakarta.persistence.*;
import java.io.Serializable;

/** Составной ключ позиции заявки: один вид ресурса встречается в заявке только один раз. */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class RequestItemId implements Serializable {
    @Column(name = "request_id")
    private Integer requestId;

    @Column(name = "resource_type_id")
    private Integer resourceTypeId;

}

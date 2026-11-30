package ru.itmo.pathologic.entity;

import lombok.EqualsAndHashCode;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Getter;
import jakarta.persistence.*;
import java.io.Serializable;

/** Составной ключ позиции груза: идентификатор рейса вместе с идентификатором ресурса. */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class TripItemId implements Serializable {
    @Column(name = "trip_id")
    private Integer tripId;

    @Column(name = "resource_type_id")
    private Integer resourceTypeId;

}

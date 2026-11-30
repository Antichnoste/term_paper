package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class TripItemId implements Serializable {
    @Column(name="trip_id")
    private Integer tripId;
    @Column(name="resource_type_id")
    private Integer resourceTypeId;
    public TripItemId() {}
    public TripItemId(Integer tripId,Integer resourceTypeId) {
        this.tripId=tripId;
        this.resourceTypeId=resourceTypeId;
    }
    public Integer getTripId() { return tripId; }
    public void setTripId(Integer value) { this.tripId=value; }
    public Integer getResourceTypeId() { return resourceTypeId; }
    public void setResourceTypeId(Integer value) { this.resourceTypeId=value; }
    @Override public boolean equals(Object other) {
        return other instanceof TripItemId that && Objects.equals(tripId,that.tripId) && Objects.equals(resourceTypeId,that.resourceTypeId);
    }
    @Override public int hashCode() { return Objects.hash(tripId,resourceTypeId); }
}


package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class RequestItemId implements Serializable {
    @Column(name="request_id")
    private Integer requestId;
    @Column(name="resource_type_id")
    private Integer resourceTypeId;
    public RequestItemId() {}
    public RequestItemId(Integer requestId,Integer resourceTypeId) {
        this.requestId=requestId;
        this.resourceTypeId=resourceTypeId;
    }
    public Integer getRequestId() { return requestId; }
    public void setRequestId(Integer value) { this.requestId=value; }
    public Integer getResourceTypeId() { return resourceTypeId; }
    public void setResourceTypeId(Integer value) { this.resourceTypeId=value; }
    @Override public boolean equals(Object other) {
        return other instanceof RequestItemId that && Objects.equals(requestId,that.requestId) && Objects.equals(resourceTypeId,that.resourceTypeId);
    }
    @Override public int hashCode() { return Objects.hash(requestId,resourceTypeId); }
}


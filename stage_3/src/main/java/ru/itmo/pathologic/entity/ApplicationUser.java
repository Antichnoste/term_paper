package ru.itmo.pathologic.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name="app_user")
public class ApplicationUser {
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    @Column(name="user_id", nullable=false)
    private Integer userId;
    @Column(name="login", nullable=false)
    private String login;
    @JsonIgnore
    @Column(name="password_hash", nullable=false)
    private String passwordHash;
    @Column(name="name", nullable=false)
    private String name;
    @Column(name="role", nullable=false)
    private String role;
    @Column(name="district_id", nullable=false)
    private Integer districtId;
    @Column(name="exit_allowed", nullable=false)
    private Boolean exitAllowed;
    @Column(name="permission_reason", nullable=true)
    private String permissionReason;
    @Column(name="updated_at", nullable=false, insertable=false, updatable=false)
    private OffsetDateTime updatedAt;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="district_id", insertable=false, updatable=false)
    private District districtIdReference;
    public ApplicationUser() {}
    public Integer getUserId() { return userId; }
    public void setUserId(Integer value) { userId=value; }
    public String getLogin() { return login; }
    public void setLogin(String value) { login=value; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String value) { passwordHash=value; }
    public String getName() { return name; }
    public void setName(String value) { name=value; }
    public String getRole() { return role; }
    public void setRole(String value) { role=value; }
    public Integer getDistrictId() { return districtId; }
    public void setDistrictId(Integer value) { districtId=value; }
    public Boolean getExitAllowed() { return exitAllowed; }
    public void setExitAllowed(Boolean value) { exitAllowed=value; }
    public String getPermissionReason() { return permissionReason; }
    public void setPermissionReason(String value) { permissionReason=value; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime value) { updatedAt=value; }
}


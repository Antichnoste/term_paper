package ru.itmo.pathologic.entity;

import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Getter;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
import com.fasterxml.jackson.annotation.JsonIgnore;

/** Учетная запись жителя или сотрудника. Служебная роль не отменяет личные возможности пациента. */
@Entity
@Table(name = "app_user")
@Getter
@Setter
@NoArgsConstructor
public class ApplicationUser {
    // Идентификатор выдает последовательность serial в PostgreSQL.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id", nullable = false)
    private Integer userId;

    @Column(name = "login", nullable = false)
    private String login;

    // Хеш пароля никогда не возвращаем в JSON.
    @JsonIgnore
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "role", nullable = false)
    private String role;

    @Column(name = "district_id", nullable = false)
    private Integer districtId;

    @Column(name = "exit_allowed", nullable = false)
    private Boolean exitAllowed;

    @Column(name = "permission_reason", nullable = true)
    private String permissionReason;

    // Поле обновляет триггер БД, поэтому JPA не включает его в INSERT и UPDATE.
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime updatedAt;

}

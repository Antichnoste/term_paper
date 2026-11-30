package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import ru.itmo.pathologic.entity.*;

/** JPA-доступ к сущности AuditLog. Метод lockById блокирует строку до конца транзакции. */
public interface AuditLogRepository extends JpaRepository<AuditLog, Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from AuditLog e where e.logId = :id")
    java.util.Optional<AuditLog> lockById(Integer id);
}

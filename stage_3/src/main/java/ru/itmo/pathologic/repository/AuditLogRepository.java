package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.pathologic.entity.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, Integer> {
    default void add(int userId, String tableName, String operation, Object key) {
        AuditLog entry = new AuditLog();
        entry.setUserId(userId);
        entry.setTableName(tableName);
        entry.setOperation(operation);
        entry.setRecordKey(key.toString());
        save(entry);
    }
}

package ru.itmo.pathologic.repository;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ru.itmo.pathologic.entity.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, Integer> {
    @Query(value = """
            SELECT DISTINCT ON (record_key) * FROM pathologic_audit_log
            WHERE table_name = :table AND operation NOT IN ('REGISTER', 'ROLE')
            ORDER BY record_key, log_id DESC
            """, nativeQuery = true)
    List<AuditLog> latest(String table);

    default Map<String, AuditLog> byRecord(String table) {
        return latest(table).stream().collect(Collectors.toMap(AuditLog::getRecordKey, e -> e));
    }

    default void add(int userId, String tableName, String operation, Object key) {
        AuditLog entry = new AuditLog();
        entry.setUserId(userId);
        entry.setTableName(tableName);
        entry.setOperation(operation);
        entry.setRecordKey(key.toString());
        save(entry);
    }
}

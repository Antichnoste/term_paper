package ru.itmo.pathologic.service;

import lombok.RequiredArgsConstructor;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.pathologic.entity.AuditLog;
import ru.itmo.pathologic.repository.AuditLogRepository;

/** Общие операции JPA: сохранение с загрузкой значений БД и запись прикладного аудита. */
@Component
@RequiredArgsConstructor
public class PersistenceSupport {
    private final EntityManager entities;

    public <T, I> T save(JpaRepository<T, I> repository, T value) {
        T stored = repository.saveAndFlush(value);
        // Загружаем значения, которые заполнила БД, например updated_at.
        entities.refresh(stored);
        return stored;
    }

    public void audit(
            AuditLogRepository logs,
            int actor,
            String table,
            String operation,
            Object key) {
        AuditLog event = new AuditLog();
        event.setUserId(actor);
        event.setTableName(table);
        event.setOperation(operation);
        event.setRecordKey(key.toString());
        logs.save(event);
    }
}

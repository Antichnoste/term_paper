package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import ru.itmo.pathologic.entity.*;

/** JPA-доступ к сущности Sample. Метод lockById блокирует строку до конца транзакции. */
public interface SampleRepository extends JpaRepository<Sample, Integer> {
    java.util.List<Sample> findByExpeditionId(Integer expeditionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Sample e where e.sampleId = :id")
    java.util.Optional<Sample> lockById(Integer id);
}

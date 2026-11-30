package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import ru.itmo.pathologic.entity.*;

/** JPA-доступ к сущности MeatBatch. Метод lockById блокирует строку до конца транзакции. */
public interface MeatBatchRepository extends JpaRepository<MeatBatch, Integer> {
    java.util.List<MeatBatch> findByTripId(Integer tripId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from MeatBatch e where e.batchId = :id")
    java.util.Optional<MeatBatch> lockById(Integer id);
}

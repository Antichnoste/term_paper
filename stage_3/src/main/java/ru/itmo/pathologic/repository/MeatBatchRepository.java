package ru.itmo.pathologic.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import ru.itmo.pathologic.entity.MeatBatch;

public interface MeatBatchRepository extends JpaRepository<MeatBatch, Integer> {
    List<MeatBatch> findByTripId(Integer tripId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from MeatBatch e where e.batchId = :id")
    Optional<MeatBatch> lockById(Integer id);
}

package ru.itmo.pathologic.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import ru.itmo.pathologic.entity.Sample;

public interface SampleRepository extends JpaRepository<Sample, Integer> {
    List<Sample> findByExpeditionId(Integer expeditionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Sample e where e.sampleId = :id")
    Optional<Sample> lockById(Integer id);
}

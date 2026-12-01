package ru.itmo.pathologic.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import ru.itmo.pathologic.entity.Expedition;

public interface ExpeditionRepository extends JpaRepository<Expedition, Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Expedition e where e.expeditionId = :id")
    Optional<Expedition> lockById(Integer id);
}

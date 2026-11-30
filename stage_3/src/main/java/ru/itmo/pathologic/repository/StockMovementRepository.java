package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import ru.itmo.pathologic.entity.*;

public interface StockMovementRepository extends JpaRepository<StockMovement,Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from StockMovement e where e.movementId = :id")
    java.util.Optional<StockMovement> lockById(Integer id);
}


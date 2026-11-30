package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import ru.itmo.pathologic.entity.*;

public interface WarehouseRepository extends JpaRepository<Warehouse,Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Warehouse e where e.warehouseId = :id")
    java.util.Optional<Warehouse> lockById(Integer id);
}


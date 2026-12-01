package ru.itmo.pathologic.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import ru.itmo.pathologic.entity.Relocation;

public interface RelocationRepository extends JpaRepository<Relocation, Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Relocation e where e.relocationId = :id")
    Optional<Relocation> lockById(Integer id);
}

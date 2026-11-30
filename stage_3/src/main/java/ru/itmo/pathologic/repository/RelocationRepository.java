package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import ru.itmo.pathologic.entity.*;

/** JPA-доступ к сущности Relocation. Метод lockById блокирует строку до конца транзакции. */
public interface RelocationRepository extends JpaRepository<Relocation, Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Relocation e where e.relocationId = :id")
    java.util.Optional<Relocation> lockById(Integer id);
}

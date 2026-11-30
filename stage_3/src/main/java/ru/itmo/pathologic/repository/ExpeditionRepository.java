package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import ru.itmo.pathologic.entity.*;

/** JPA-доступ к сущности Expedition. Метод lockById блокирует строку до конца транзакции. */
public interface ExpeditionRepository extends JpaRepository<Expedition, Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Expedition e where e.expeditionId = :id")
    java.util.Optional<Expedition> lockById(Integer id);
}

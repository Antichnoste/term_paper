package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import ru.itmo.pathologic.entity.*;

/** JPA-доступ к сущности Experiment. Метод lockById блокирует строку до конца транзакции. */
public interface ExperimentRepository extends JpaRepository<Experiment, Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Experiment e where e.experimentId = :id")
    java.util.Optional<Experiment> lockById(Integer id);
}

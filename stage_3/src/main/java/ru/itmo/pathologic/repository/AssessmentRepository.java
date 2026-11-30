package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import ru.itmo.pathologic.entity.*;

/** JPA-доступ к сущности Assessment. Метод lockById блокирует строку до конца транзакции. */
public interface AssessmentRepository extends JpaRepository<Assessment, Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Assessment e where e.assessmentId = :id")
    java.util.Optional<Assessment> lockById(Integer id);
}

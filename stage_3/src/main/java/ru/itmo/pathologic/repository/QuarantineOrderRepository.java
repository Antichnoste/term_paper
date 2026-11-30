package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import ru.itmo.pathologic.entity.*;

/** JPA-доступ к сущности QuarantineOrder. Метод lockById блокирует строку до конца транзакции. */
public interface QuarantineOrderRepository extends JpaRepository<QuarantineOrder, Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from QuarantineOrder e where e.orderId = :id")
    java.util.Optional<QuarantineOrder> lockById(Integer id);
}

package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import ru.itmo.pathologic.entity.*;

/** JPA-доступ к сущности OrderVersion. Метод lockById блокирует строку до конца транзакции. */
public interface OrderVersionRepository extends JpaRepository<OrderVersion, Integer> {
    java.util.List<OrderVersion> findByOrderIdOrderByNumberDesc(Integer orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from OrderVersion e where e.versionId = :id")
    java.util.Optional<OrderVersion> lockById(Integer id);
}

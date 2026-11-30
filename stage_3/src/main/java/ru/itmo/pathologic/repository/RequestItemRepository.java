package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import ru.itmo.pathologic.entity.*;

/** JPA-доступ к сущности RequestItem. Метод lockById блокирует строку до конца транзакции. */
public interface RequestItemRepository extends JpaRepository<RequestItem, RequestItemId> {
    java.util.List<RequestItem> findByIdRequestId(Integer requestId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from RequestItem e where e.id = :id")
    java.util.Optional<RequestItem> lockById(RequestItemId id);
}

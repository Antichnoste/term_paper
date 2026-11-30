package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import ru.itmo.pathologic.entity.*;

/** JPA-доступ к сущности ResourceRequest. Метод lockById блокирует строку до конца транзакции. */
public interface ResourceRequestRepository extends JpaRepository<ResourceRequest, Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from ResourceRequest e where e.requestId = :id")
    java.util.Optional<ResourceRequest> lockById(Integer id);
}

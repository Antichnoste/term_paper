package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import ru.itmo.pathologic.entity.*;

/** JPA-доступ к сущности ResourceType. Метод lockById блокирует строку до конца транзакции. */
public interface ResourceTypeRepository extends JpaRepository<ResourceType, Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from ResourceType e where e.resourceTypeId = :id")
    java.util.Optional<ResourceType> lockById(Integer id);
}

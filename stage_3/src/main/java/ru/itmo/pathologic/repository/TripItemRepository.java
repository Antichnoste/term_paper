package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import ru.itmo.pathologic.entity.*;

/** JPA-доступ к сущности TripItem. Метод lockById блокирует строку до конца транзакции. */
public interface TripItemRepository extends JpaRepository<TripItem, TripItemId> {
    java.util.List<TripItem> findByIdTripId(Integer tripId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from TripItem e where e.id = :id")
    java.util.Optional<TripItem> lockById(TripItemId id);
}

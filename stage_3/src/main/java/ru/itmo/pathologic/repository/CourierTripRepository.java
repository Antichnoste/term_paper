package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import ru.itmo.pathologic.entity.*;

/** JPA-доступ к сущности CourierTrip. Метод lockById блокирует строку до конца транзакции. */
public interface CourierTripRepository extends JpaRepository<CourierTrip, Integer> {
    java.util.List<CourierTrip> findByRequestId(Integer requestId);

    java.util.List<CourierTrip> findByCourierIdOrderByCreatedAtDesc(Integer courierId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from CourierTrip e where e.tripId = :id")
    java.util.Optional<CourierTrip> lockById(Integer id);
}

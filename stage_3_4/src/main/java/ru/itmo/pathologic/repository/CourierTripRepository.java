package ru.itmo.pathologic.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import ru.itmo.pathologic.entity.CourierTrip;

public interface CourierTripRepository extends JpaRepository<CourierTrip, Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<CourierTrip> findByRequestId(Integer requestId);

    List<CourierTrip> findByCourierIdOrderByCreatedAtDesc(Integer courierId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from CourierTrip e where e.tripId = :id")
    Optional<CourierTrip> lockById(Integer id);
}

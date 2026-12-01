package ru.itmo.pathologic.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.pathologic.entity.TripItem;
import ru.itmo.pathologic.entity.TripItemId;

public interface TripItemRepository extends JpaRepository<TripItem, TripItemId> {
    List<TripItem> findByIdTripId(Integer tripId);
}

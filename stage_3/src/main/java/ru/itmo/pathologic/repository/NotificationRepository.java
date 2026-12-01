package ru.itmo.pathologic.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import ru.itmo.pathologic.entity.Notification;

public interface NotificationRepository extends JpaRepository<Notification, Integer> {
    List<Notification> findByUserIdOrderByCreatedAtDesc(Integer userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Notification e where e.notificationId = :id")
    Optional<Notification> lockById(Integer id);
}

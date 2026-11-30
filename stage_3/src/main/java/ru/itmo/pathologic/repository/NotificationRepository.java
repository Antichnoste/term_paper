package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import ru.itmo.pathologic.entity.*;

/** JPA-доступ к сущности Notification. Метод lockById блокирует строку до конца транзакции. */
public interface NotificationRepository extends JpaRepository<Notification, Integer> {
    java.util.List<Notification> findByUserIdOrderByCreatedAtDesc(Integer userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Notification e where e.notificationId = :id")
    java.util.Optional<Notification> lockById(Integer id);
}

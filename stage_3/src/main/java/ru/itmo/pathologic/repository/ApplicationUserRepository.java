package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import ru.itmo.pathologic.entity.*;

/** JPA-доступ к сущности ApplicationUser. Метод lockById блокирует строку до конца транзакции. */
public interface ApplicationUserRepository extends JpaRepository<ApplicationUser, Integer> {
    java.util.Optional<ApplicationUser> findByLogin(String login);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from ApplicationUser e where e.userId = :id")
    java.util.Optional<ApplicationUser> lockById(Integer id);
}

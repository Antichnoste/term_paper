package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import ru.itmo.pathologic.entity.*;

/** JPA-доступ к сущности District. Метод lockById блокирует строку до конца транзакции. */
public interface DistrictRepository extends JpaRepository<District, Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from District e where e.districtId = :id")
    java.util.Optional<District> lockById(Integer id);
}

package ru.itmo.pathologic.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import ru.itmo.pathologic.entity.ApplicationUser;

public interface ApplicationUserRepository extends JpaRepository<ApplicationUser, Integer> {
    Optional<ApplicationUser> findByLogin(String login);

    boolean existsByUserIdAndRoleAndRoleVersion(int userId, String role, int roleVersion);

    @Query(value = """
            SELECT EXISTS (SELECT FROM pathologic_medical_visit WHERE doctor_id = :id AND status = 'scheduled')
                OR EXISTS (SELECT FROM pathologic_experiment WHERE doctor_id = :id AND result IS NULL)
                OR EXISTS (SELECT FROM pathologic_courier_trip WHERE courier_id = :id AND status IN ('planned','accepted','in_transit'))
                OR EXISTS (SELECT FROM pathologic_expedition WHERE coordinator_id = :id AND status IN ('planned','in_progress'))
                OR EXISTS (SELECT FROM pathologic_relocation WHERE coordinator_id = :id AND status = 'planned')
            """, nativeQuery = true)
    boolean hasActiveWork(int id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from ApplicationUser e where e.userId = :id")
    Optional<ApplicationUser> lockById(Integer id);
}

package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import ru.itmo.pathologic.entity.*;

/** JPA-доступ к сущности MedicalVisit. Метод lockById блокирует строку до конца транзакции. */
public interface MedicalVisitRepository extends JpaRepository<MedicalVisit, Integer> {
    java.util.List<MedicalVisit> findByPatientIdOrderByScheduledAtDesc(Integer patientId);

    java.util.List<MedicalVisit> findByDoctorIdOrderByScheduledAtAsc(Integer doctorId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from MedicalVisit e where e.visitId = :id")
    java.util.Optional<MedicalVisit> lockById(Integer id);
}

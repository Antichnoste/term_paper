package ru.itmo.pathologic.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import ru.itmo.pathologic.entity.MedicalVisit;

public interface MedicalVisitRepository extends JpaRepository<MedicalVisit, Integer> {
    List<MedicalVisit> findByPatientIdOrderByScheduledAtDesc(Integer patientId);

    List<MedicalVisit> findByDoctorIdOrderByScheduledAtAsc(Integer doctorId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from MedicalVisit e where e.visitId = :id")
    Optional<MedicalVisit> lockById(Integer id);
}

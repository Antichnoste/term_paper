package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.pathologic.entity.Assessment;

public interface AssessmentRepository extends JpaRepository<Assessment, Integer> {}

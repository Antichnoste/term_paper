package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.pathologic.entity.District;

public interface DistrictRepository extends JpaRepository<District, Integer> {}

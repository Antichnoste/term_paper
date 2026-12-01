package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.pathologic.entity.StockMovement;

public interface StockMovementRepository extends JpaRepository<StockMovement, Integer> {}

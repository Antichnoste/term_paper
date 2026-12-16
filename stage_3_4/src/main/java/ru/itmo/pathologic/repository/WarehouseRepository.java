package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.pathologic.entity.Warehouse;

public interface WarehouseRepository extends JpaRepository<Warehouse, Integer> {}

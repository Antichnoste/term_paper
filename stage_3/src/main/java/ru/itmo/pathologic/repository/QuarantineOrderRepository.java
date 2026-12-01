package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.pathologic.entity.QuarantineOrder;

public interface QuarantineOrderRepository extends JpaRepository<QuarantineOrder, Integer> {}

package ru.itmo.pathologic.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.pathologic.entity.OrderVersion;

public interface OrderVersionRepository extends JpaRepository<OrderVersion, Integer> {
    List<OrderVersion> findByOrderIdOrderByNumberDesc(Integer orderId);
}

package ru.itmo.pathologic.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.pathologic.entity.RequestItem;
import ru.itmo.pathologic.entity.RequestItemId;

public interface RequestItemRepository extends JpaRepository<RequestItem, RequestItemId> {
    List<RequestItem> findByIdRequestId(Integer requestId);
}

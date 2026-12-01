package ru.itmo.pathologic.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import ru.itmo.pathologic.entity.ResourceRequest;

public interface ResourceRequestRepository extends JpaRepository<ResourceRequest, Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from ResourceRequest e where e.requestId = :id")
    Optional<ResourceRequest> lockById(Integer id);
}

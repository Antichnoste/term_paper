package ru.itmo.pathologic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.pathologic.entity.ResourceType;

public interface ResourceTypeRepository extends JpaRepository<ResourceType, Integer> {}

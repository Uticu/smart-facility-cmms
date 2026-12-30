package com.utcn.cmms.repository;

import com.utcn.cmms.model.AllocatableResource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AllocatableResourceRepository extends JpaRepository<AllocatableResource, Integer> {

    Optional<AllocatableResource> findBySerialNumber(String serialNumber);

    boolean existsBySerialNumber(String serialNumber);

    List<AllocatableResource> findByResourceTypeIgnoreCase(String resourceType);
}

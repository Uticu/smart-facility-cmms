package com.utcn.cmms.repository;

import com.utcn.cmms.enums.AssetStatus;
import com.utcn.cmms.model.Asset;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AssetRepository extends JpaRepository<Asset, Integer> {

    Optional<Asset> findBySerialNumber(String serialNumber);

    boolean existsBySerialNumber(String serialNumber);

    Page<Asset> findByLocationContainingIgnoreCase(String location, Pageable pageable);

    Page<Asset> findByStatus(AssetStatus status, Pageable pageable);

    Page<Asset> findByCategoryIgnoreCase(String category, Pageable pageable);
}

package com.utcn.cmms.repository;

import com.utcn.cmms.model.InventoryItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface InventoryRepository extends JpaRepository<InventoryItem, Integer> {

    Optional<InventoryItem> findBySku(String sku);

    boolean existsBySku(String sku);

    Page<InventoryItem> findByNameContainingIgnoreCase(String name, Pageable pageable);
}

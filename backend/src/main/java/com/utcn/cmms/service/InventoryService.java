package com.utcn.cmms.service;

import com.utcn.cmms.dto.*;
import com.utcn.cmms.event.LowStockEvent;
import com.utcn.cmms.model.InventoryItem;
import com.utcn.cmms.repository.InventoryRepository;
import jakarta.persistence.OptimisticLockException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

@Service
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final ApplicationEventPublisher eventPublisher;

    public InventoryService(
            InventoryRepository inventoryRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.inventoryRepository = inventoryRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public InventoryItemResponseDTO createItem(InventoryItemRequestDTO request) {
        String sku = request.sku().trim();

        if (inventoryRepository.existsBySku(sku)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Inventory item with SKU '" + sku + "' already exists"
            );
        }

        InventoryItem item = new InventoryItem();
        item.setSku(sku);
        item.setName(request.name().trim());
        item.setDescription(request.description() != null ? request.description().trim() : null);
        item.setStockQuantity(request.stockQuantity() != null ? request.stockQuantity() : 0);
        item.setMinRestockThreshold(request.minRestockThreshold() != null ? request.minRestockThreshold() : 5);
        item.setUnitPrice(request.unitPrice());

        return InventoryItemResponseDTO.fromEntity(inventoryRepository.save(item));
    }

    @Transactional(readOnly = true)
    public Page<InventoryItemResponseDTO> getAllItems(String name, Pageable pageable) {
        Page<InventoryItem> page;
        if (name != null && !name.isBlank()) {
            page = inventoryRepository.findByNameContainingIgnoreCase(name.trim(), pageable);
        } else {
            page = inventoryRepository.findAll(pageable);
        }
        return page.map(InventoryItemResponseDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public List<InventoryItemResponseDTO> getLowStockItems() {
        return inventoryRepository.findAll().stream()
                .filter(InventoryItem::isLowStock)
                .map(InventoryItemResponseDTO::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public InventoryItemResponseDTO getItemBySku(String sku) {
        return InventoryItemResponseDTO.fromEntity(findItemOrThrow(sku));
    }

    @Transactional
    public InventoryItemResponseDTO updateItemDetails(String sku, InventoryItemUpdateDTO request) {
        InventoryItem item = findItemOrThrow(sku);
        verifyExpectedVersion(item, request.expectedVersion());

        item.setName(request.name().trim());
        item.setDescription(request.description() != null ? request.description().trim() : null);
        item.setMinRestockThreshold(request.minRestockThreshold());
        item.setUnitPrice(request.unitPrice());

        InventoryItem saved = saveAndFlushWithOptimisticLock(item);
        if (saved.isLowStock()) {
            publishLowStockEvent(saved);
        }
        return InventoryItemResponseDTO.fromEntity(saved);
    }

    // Overload util pentru apeluri interne din alte module (ex. ResourceAllocationService )
    @Transactional
    public InventoryItemResponseDTO deductStock(String sku, int quantity) {
        return deductStock(sku, new StockDeductionRequestDTO(quantity, null));
    }

    @Transactional
    public InventoryItemResponseDTO deductStock(String sku, StockDeductionRequestDTO request) {
        if (request.quantity() == null || request.quantity() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity must be greater than zero");
        }

        InventoryItem item = findItemOrThrow(sku);
        verifyExpectedVersion(item, request.expectedVersion());

        if (item.getStockQuantity() < request.quantity()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Insufficient stock for SKU '" + item.getSku()
                            + "'. Available: " + item.getStockQuantity()
                            + ", requested: " + request.quantity()
            );
        }

        item.setStockQuantity(item.getStockQuantity() - request.quantity());
        InventoryItem saved = saveAndFlushWithOptimisticLock(item);

        if (saved.isLowStock()) {
            publishLowStockEvent(saved);
        }
        return InventoryItemResponseDTO.fromEntity(saved);
    }

    @Transactional
    public InventoryItemResponseDTO adjustStock(String sku, StockAdjustmentRequestDTO request) {
        if (request.delta() == null || request.delta() == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Adjustment delta cannot be zero");
        }

        InventoryItem item = findItemOrThrow(sku);
        verifyExpectedVersion(item, request.expectedVersion());

        int updatedStock = item.getStockQuantity() + request.delta();
        if (updatedStock < 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Stock quantity cannot become negative for SKU '" + item.getSku()
                            + "'. Available: " + item.getStockQuantity()
                            + ", delta: " + request.delta()
            );
        }

        item.setStockQuantity(updatedStock);
        InventoryItem saved = saveAndFlushWithOptimisticLock(item);

        if (request.delta() < 0 && saved.isLowStock()) {
            publishLowStockEvent(saved);
        }
        return InventoryItemResponseDTO.fromEntity(saved);
    }

    private InventoryItem findItemOrThrow(String sku) {
        return inventoryRepository.findBySku(sku.trim())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Inventory item not found with SKU: " + sku
                ));
    }

    private void verifyExpectedVersion(InventoryItem item, Integer expectedVersion) {
        if (expectedVersion != null && !Objects.equals(item.getVersion(), expectedVersion)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Concurrent modification detected for SKU '" + item.getSku()
                            + "'. Expected version " + expectedVersion
                            + ", current version is " + item.getVersion()
                            + ". Please refresh and retry."
            );
        }
    }

    private InventoryItem saveAndFlushWithOptimisticLock(InventoryItem item) {
        try {
            return inventoryRepository.saveAndFlush(item);
        } catch (ObjectOptimisticLockingFailureException | OptimisticLockException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Concurrent stock update conflict for SKU '" + item.getSku()
                            + "'. Please refresh and retry.",
                    ex
            );
        }
    }

    private void publishLowStockEvent(InventoryItem item) {
        eventPublisher.publishEvent(new LowStockEvent(
                item.getSku(),
                item.getName(),
                item.getStockQuantity(),
                item.getMinRestockThreshold()
        ));
    }
}

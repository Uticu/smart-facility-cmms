package com.utcn.cmms.controller;

import com.utcn.cmms.dto.*;
import com.utcn.cmms.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('DISPATCHER', 'ADMIN')")
    public ResponseEntity<InventoryItemResponseDTO> createItem(
            @Valid @RequestBody InventoryItemRequestDTO request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(inventoryService.createItem(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('TECHNICIAN', 'DISPATCHER', 'ADMIN')")
    public ResponseEntity<Page<InventoryItemResponseDTO>> getAllItems(
            @RequestParam(required = false) String name,
            @PageableDefault(size = 10, sort = "sku", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        return ResponseEntity.ok(inventoryService.getAllItems(name, pageable));
    }

    @GetMapping("/low-stock")
    @PreAuthorize("hasAnyRole('DISPATCHER', 'ADMIN')")
    public ResponseEntity<List<InventoryItemResponseDTO>> getLowStockItems() {
        return ResponseEntity.ok(inventoryService.getLowStockItems());
    }

    @GetMapping("/{sku}")
    @PreAuthorize("hasAnyRole('TECHNICIAN', 'DISPATCHER', 'ADMIN')")
    public ResponseEntity<InventoryItemResponseDTO> getItemBySku(@PathVariable String sku) {
        return ResponseEntity.ok(inventoryService.getItemBySku(sku));
    }

    @PutMapping("/{sku}")
    @PreAuthorize("hasAnyRole('DISPATCHER', 'ADMIN')")
    public ResponseEntity<InventoryItemResponseDTO> updateItemDetails(
            @PathVariable String sku,
            @Valid @RequestBody InventoryItemUpdateDTO request
    ) {
        return ResponseEntity.ok(inventoryService.updateItemDetails(sku, request));
    }

    @PostMapping("/{sku}/deduct")
    @PreAuthorize("hasAnyRole('TECHNICIAN', 'DISPATCHER', 'ADMIN')")
    public ResponseEntity<InventoryItemResponseDTO> deductStock(
            @PathVariable String sku,
            @Valid @RequestBody StockDeductionRequestDTO request
    ) {
        return ResponseEntity.ok(inventoryService.deductStock(sku, request));
    }

    @PostMapping("/{sku}/adjust")
    @PreAuthorize("hasAnyRole('DISPATCHER', 'ADMIN')")
    public ResponseEntity<InventoryItemResponseDTO> adjustStock(
            @PathVariable String sku,
            @Valid @RequestBody StockAdjustmentRequestDTO request
    ) {
        return ResponseEntity.ok(inventoryService.adjustStock(sku, request));
    }
}

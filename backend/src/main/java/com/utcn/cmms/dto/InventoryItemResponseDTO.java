package com.utcn.cmms.dto;

import com.utcn.cmms.model.InventoryItem;

import java.math.BigDecimal;

public record InventoryItemResponseDTO(
        String sku,
        String name,
        String description,
        Integer stockQuantity,
        Integer minRestockThreshold,
        BigDecimal unitPrice,
        boolean lowStock,
        Integer version
) {
    public static InventoryItemResponseDTO fromEntity(InventoryItem item) {
        return new InventoryItemResponseDTO(
                item.getSku(),
                item.getName(),
                item.getDescription(),
                item.getStockQuantity(),
                item.getMinRestockThreshold(),
                item.getUnitPrice(),
                item.isLowStock(),
                item.getVersion()
        );
    }
}

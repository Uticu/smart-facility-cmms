package com.utcn.cmms.event;

public record LowStockEvent(
        String sku,
        String name,
        Integer currentQuantity,
        Integer minRestockThreshold
) {}

package com.utcn.cmms.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class LowStockEventListener {

    private static final Logger log = LoggerFactory.getLogger(LowStockEventListener.class);

    @EventListener
    public void handleLowStockEvent(LowStockEvent event) {
        log.warn(
                "LOW STOCK ALERT - SKU: {}, Name: {}, Available: {}, Threshold: {}",
                event.sku(),
                event.name(),
                event.currentQuantity(),
                event.minRestockThreshold()
        );
    }
}

package com.ptudpm.ordersaga.inventory.api;

public record InventoryProductResponse(
        String productCode,
        String productName,
        Integer availableQuantity
) {
}

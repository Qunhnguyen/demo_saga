package com.ptudpm.ordersaga.inventory.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record ReserveInventoryRequest(
        @NotNull(message = "orderId is required")
        UUID orderId,
        @NotEmpty(message = "items must not be empty")
        List<@Valid ReserveInventoryItemRequest> items
) {
    public record ReserveInventoryItemRequest(
            @NotBlank(message = "productCode is required")
            String productCode,
            @NotNull(message = "quantity is required")
            @Min(value = 1, message = "quantity must be greater than 0")
            Integer quantity
    ) {
    }
}

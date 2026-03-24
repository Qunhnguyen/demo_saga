package com.ptudpm.ordersaga.order.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

public record CreateOrderRequest(
        @NotBlank(message = "customerId is required")
        String customerId,
        @NotEmpty(message = "items must not be empty")
        List<@Valid OrderItemRequest> items,
        @NotNull(message = "payment is required")
        @Valid PaymentRequest payment
) {
    public record OrderItemRequest(
            @NotBlank(message = "productCode is required")
            String productCode,
            @NotNull(message = "quantity is required")
            @Min(value = 1, message = "quantity must be greater than 0")
            Integer quantity,
            @NotNull(message = "unitPrice is required")
            @DecimalMin(value = "0.01", message = "unitPrice must be greater than 0")
            BigDecimal unitPrice
    ) {
    }

    public record PaymentRequest(
            @NotBlank(message = "method is required")
            String method,
            @NotBlank(message = "sourceRef is required")
            String sourceRef
    ) {
    }
}

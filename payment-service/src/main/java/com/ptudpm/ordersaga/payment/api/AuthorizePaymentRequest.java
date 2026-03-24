package com.ptudpm.ordersaga.payment.api;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record AuthorizePaymentRequest(
        @NotNull(message = "orderId is required")
        UUID orderId,
        @NotNull(message = "amount is required")
        @DecimalMin(value = "0.01", message = "amount must be greater than 0")
        BigDecimal amount,
        @NotBlank(message = "method is required")
        String method,
        @NotBlank(message = "sourceRef is required")
        String sourceRef
) {
}

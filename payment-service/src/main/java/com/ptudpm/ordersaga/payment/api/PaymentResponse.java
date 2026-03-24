package com.ptudpm.ordersaga.payment.api;

import com.ptudpm.ordersaga.payment.domain.PaymentStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record PaymentResponse(
        UUID paymentId,
        UUID orderId,
        BigDecimal amount,
        String paymentMethod,
        String sourceRef,
        PaymentStatus status,
        OffsetDateTime processedAt
) {
}

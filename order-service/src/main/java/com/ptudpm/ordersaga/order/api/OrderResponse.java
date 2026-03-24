package com.ptudpm.ordersaga.order.api;

import com.ptudpm.ordersaga.order.domain.OrderSagaStep;
import com.ptudpm.ordersaga.order.domain.OrderStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
        UUID orderId,
        String customerId,
        OrderStatus status,
        BigDecimal totalAmount,
        String failureReason,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        List<OrderItemResponse> items,
        List<OrderSagaEventResponse> sagaTimeline
) {
    public record OrderItemResponse(
            String productCode,
            Integer quantity,
            BigDecimal unitPrice
    ) {
    }

    public record OrderSagaEventResponse(
            OrderSagaStep step,
            String serviceName,
            OrderStatus orderStatus,
            String message,
            OffsetDateTime recordedAt
    ) {
    }
}

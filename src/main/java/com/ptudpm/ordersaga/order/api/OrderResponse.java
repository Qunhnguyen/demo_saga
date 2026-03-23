package com.ptudpm.ordersaga.order.api;

import com.ptudpm.ordersaga.order.OrderStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
        UUID orderId,
        String customerId,
        OrderStatus status,
        BigDecimal totalAmount,
        String failureReason,
        List<OrderItemResponse> items
) {
    public record OrderItemResponse(
            String productCode,
            Integer quantity,
            BigDecimal unitPrice
    ) {
    }
}

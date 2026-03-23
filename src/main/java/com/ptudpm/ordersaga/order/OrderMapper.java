package com.ptudpm.ordersaga.order;

import com.ptudpm.ordersaga.order.api.OrderResponse;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

@Component
public class OrderMapper {

    public OrderResponse toResponse(OrderEntity order) {
        return new OrderResponse(
                order.getId(),
                order.getCustomerId(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getFailureReason(),
                order.getItems()
                        .stream()
                        .map(this::toItemResponse)
                        .collect(Collectors.toList())
        );
    }

    private OrderResponse.OrderItemResponse toItemResponse(OrderItemEntity item) {
        return new OrderResponse.OrderItemResponse(
                item.getProductCode(),
                item.getQuantity(),
                item.getUnitPrice()
        );
    }
}

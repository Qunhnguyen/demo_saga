package com.ptudpm.ordersaga.order.api;

import com.ptudpm.ordersaga.order.domain.OrderEntity;
import com.ptudpm.ordersaga.order.domain.OrderItemEntity;
import com.ptudpm.ordersaga.order.domain.OrderSagaEventEntity;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OrderMapper {

    public OrderResponse toResponse(OrderEntity order, List<OrderSagaEventEntity> sagaEvents) {
        return new OrderResponse(
                order.getId(),
                order.getCustomerId(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getFailureReason(),
                order.getCreatedAt(),
                order.getUpdatedAt(),
                order.getItems()
                        .stream()
                        .map(this::toItemResponse)
                        .toList(),
                sagaEvents.stream()
                        .map(this::toSagaEventResponse)
                        .toList()
        );
    }

    private OrderResponse.OrderItemResponse toItemResponse(OrderItemEntity item) {
        return new OrderResponse.OrderItemResponse(
                item.getProductCode(),
                item.getQuantity(),
                item.getUnitPrice()
        );
    }

    private OrderResponse.OrderSagaEventResponse toSagaEventResponse(OrderSagaEventEntity event) {
        return new OrderResponse.OrderSagaEventResponse(
                event.getStep(),
                event.getServiceName(),
                event.getOrderStatus(),
                event.getMessage(),
                event.getRecordedAt()
        );
    }
}

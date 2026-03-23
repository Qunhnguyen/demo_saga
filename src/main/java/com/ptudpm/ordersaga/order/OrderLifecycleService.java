package com.ptudpm.ordersaga.order;

import com.ptudpm.ordersaga.order.api.CreateOrderRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Service
public class OrderLifecycleService {

    private final OrderRepository orderRepository;

    public OrderLifecycleService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Transactional
    public OrderEntity createPendingOrder(CreateOrderRequest request) {
        OrderEntity order = new OrderEntity();
        order.setId(UUID.randomUUID());
        order.setCustomerId(request.customerId());
        order.setStatus(OrderStatus.PENDING);
        order.setFailureReason(null);
        order.setCreatedAt(OffsetDateTime.now());
        order.setUpdatedAt(OffsetDateTime.now());
        order.setTotalAmount(calculateTotal(request));

        for (CreateOrderRequest.OrderItemRequest itemRequest : request.items()) {
            OrderItemEntity item = new OrderItemEntity();
            item.setProductCode(itemRequest.productCode());
            item.setQuantity(itemRequest.quantity());
            item.setUnitPrice(itemRequest.unitPrice());
            item.setCreatedAt(OffsetDateTime.now());
            order.addItem(item);
        }

        return orderRepository.save(order);
    }

    @Transactional
    public OrderEntity markInventoryReserved(UUID orderId) {
        return updateStatus(orderId, OrderStatus.INVENTORY_RESERVED, null);
    }

    @Transactional
    public OrderEntity markPaymentAuthorized(UUID orderId) {
        return updateStatus(orderId, OrderStatus.PAYMENT_AUTHORIZED, null);
    }

    @Transactional
    public OrderEntity markCompleted(UUID orderId) {
        return updateStatus(orderId, OrderStatus.COMPLETED, null);
    }

    @Transactional
    public OrderEntity markFailed(UUID orderId, String failureReason) {
        return updateStatus(orderId, OrderStatus.FAILED, failureReason);
    }

    private OrderEntity updateStatus(UUID orderId, OrderStatus status, String failureReason) {
        OrderEntity order = orderRepository.findById(orderId).orElseThrow();
        order.setStatus(status);
        order.setFailureReason(failureReason);
        order.setUpdatedAt(OffsetDateTime.now());
        return orderRepository.save(order);
    }

    private BigDecimal calculateTotal(CreateOrderRequest request) {
        return request.items()
                .stream()
                .map(item -> item.unitPrice().multiply(BigDecimal.valueOf(item.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}

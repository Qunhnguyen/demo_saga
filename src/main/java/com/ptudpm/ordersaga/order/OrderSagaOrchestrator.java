package com.ptudpm.ordersaga.order;

import com.ptudpm.ordersaga.common.BusinessException;
import com.ptudpm.ordersaga.inventory.InventoryService;
import com.ptudpm.ordersaga.order.api.CreateOrderRequest;
import com.ptudpm.ordersaga.payment.PaymentService;
import org.springframework.stereotype.Service;

@Service
public class OrderSagaOrchestrator {

    private final InventoryService inventoryService;
    private final PaymentService paymentService;
    private final OrderLifecycleService orderLifecycleService;
    private final OrderSagaEventService orderSagaEventService;

    public OrderSagaOrchestrator(
            InventoryService inventoryService,
            PaymentService paymentService,
            OrderLifecycleService orderLifecycleService,
            OrderSagaEventService orderSagaEventService
    ) {
        this.inventoryService = inventoryService;
        this.paymentService = paymentService;
        this.orderLifecycleService = orderLifecycleService;
        this.orderSagaEventService = orderSagaEventService;
    }

    public OrderEntity placeOrder(OrderEntity order, CreateOrderRequest request) {
        boolean inventoryReserved = false;
        boolean paymentAuthorized = false;

        try {
            orderSagaEventService.record(
                    order.getId(),
                    OrderSagaStep.INVENTORY_RESERVE_REQUESTED,
                    order.getStatus(),
                    "order-orchestrator",
                    "Requesting inventory reservation"
            );
            inventoryService.reserve(order);
            inventoryReserved = true;
            order = orderLifecycleService.markInventoryReserved(order.getId());

            orderSagaEventService.record(
                    order.getId(),
                    OrderSagaStep.PAYMENT_AUTHORIZATION_REQUESTED,
                    order.getStatus(),
                    "order-orchestrator",
                    "Requesting payment authorization"
            );
            paymentService.authorize(order, request.payment());
            paymentAuthorized = true;
            order = orderLifecycleService.markPaymentAuthorized(order.getId());

            return orderLifecycleService.markCompleted(order.getId());
        } catch (BusinessException exception) {
            recordFailureEvent(order.getId(), order.getStatus(), exception.getMessage(), inventoryReserved, paymentAuthorized);
            compensate(order.getId(), inventoryReserved, paymentAuthorized);
            return orderLifecycleService.markFailed(order.getId(), exception.getMessage());
        } catch (RuntimeException exception) {
            recordFailureEvent(order.getId(), order.getStatus(), "Unexpected saga failure", inventoryReserved, paymentAuthorized);
            compensate(order.getId(), inventoryReserved, paymentAuthorized);
            return orderLifecycleService.markFailed(order.getId(), "Unexpected saga failure");
        }
    }

    private void compensate(java.util.UUID orderId, boolean inventoryReserved, boolean paymentAuthorized) {
        if (paymentAuthorized) {
            paymentService.voidLatestPayment(orderId);
        }
        if (inventoryReserved) {
            inventoryService.release(orderId);
        }
    }

    private void recordFailureEvent(
            java.util.UUID orderId,
            OrderStatus orderStatus,
            String message,
            boolean inventoryReserved,
            boolean paymentAuthorized
    ) {
        OrderSagaStep failedStep = paymentAuthorized || inventoryReserved
                ? OrderSagaStep.PAYMENT_AUTHORIZATION_FAILED
                : OrderSagaStep.INVENTORY_RESERVE_FAILED;

        orderSagaEventService.record(
                orderId,
                failedStep,
                orderStatus,
                "order-orchestrator",
                message
        );
    }
}

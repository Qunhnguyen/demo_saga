package com.ptudpm.ordersaga.order.service;

import com.ptudpm.ordersaga.order.api.CreateOrderRequest;
import com.ptudpm.ordersaga.order.client.InventoryClient;
import com.ptudpm.ordersaga.order.client.PaymentClient;
import com.ptudpm.ordersaga.order.common.BusinessException;
import com.ptudpm.ordersaga.order.domain.OrderEntity;
import com.ptudpm.ordersaga.order.domain.OrderSagaStep;
import com.ptudpm.ordersaga.order.domain.OrderStatus;
import org.springframework.stereotype.Service;

@Service
public class OrderSagaOrchestrator {

    private final InventoryClient inventoryClient;
    private final PaymentClient paymentClient;
    private final OrderLifecycleService orderLifecycleService;
    private final OrderSagaEventService orderSagaEventService;

    public OrderSagaOrchestrator(
            InventoryClient inventoryClient,
            PaymentClient paymentClient,
            OrderLifecycleService orderLifecycleService,
            OrderSagaEventService orderSagaEventService
    ) {
        this.inventoryClient = inventoryClient;
        this.paymentClient = paymentClient;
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
                    "Sending reserve command to inventory-service"
            );
            inventoryClient.reserve(order.getId(), request.items());
            inventoryReserved = true;
            orderSagaEventService.record(
                    order.getId(),
                    OrderSagaStep.INVENTORY_RESERVED,
                    OrderStatus.INVENTORY_RESERVED,
                    "inventory-service",
                    "Inventory reserved successfully"
            );
            order = orderLifecycleService.markInventoryReserved(order.getId());

            orderSagaEventService.record(
                    order.getId(),
                    OrderSagaStep.PAYMENT_AUTHORIZATION_REQUESTED,
                    order.getStatus(),
                    "order-orchestrator",
                    "Sending authorize command to payment-service"
            );
            paymentClient.authorize(order.getId(), order.getTotalAmount(), request.payment());
            paymentAuthorized = true;
            orderSagaEventService.record(
                    order.getId(),
                    OrderSagaStep.PAYMENT_AUTHORIZED,
                    OrderStatus.PAYMENT_AUTHORIZED,
                    "payment-service",
                    "Payment authorized successfully"
            );
            order = orderLifecycleService.markPaymentAuthorized(order.getId());

            return orderLifecycleService.markCompleted(order.getId());
        } catch (BusinessException exception) {
            recordFailureEvent(order.getId(), order.getStatus(), exception.getMessage(), inventoryReserved);
            compensate(order.getId(), inventoryReserved, paymentAuthorized);
            return orderLifecycleService.markFailed(order.getId(), exception.getMessage());
        } catch (RuntimeException exception) {
            String message = "Unexpected saga failure";
            recordFailureEvent(order.getId(), order.getStatus(), message, inventoryReserved);
            compensate(order.getId(), inventoryReserved, paymentAuthorized);
            return orderLifecycleService.markFailed(order.getId(), message);
        }
    }

    private void compensate(java.util.UUID orderId, boolean inventoryReserved, boolean paymentAuthorized) {
        if (paymentAuthorized) {
            orderSagaEventService.record(
                    orderId,
                    OrderSagaStep.PAYMENT_VOID_REQUESTED,
                    OrderStatus.FAILED,
                    "order-orchestrator",
                    "Requesting payment compensation"
            );
            paymentClient.voidLatestPayment(orderId);
            orderSagaEventService.record(
                    orderId,
                    OrderSagaStep.PAYMENT_VOIDED,
                    OrderStatus.FAILED,
                    "payment-service",
                    "Payment voided successfully"
            );
        }

        if (inventoryReserved) {
            orderSagaEventService.record(
                    orderId,
                    OrderSagaStep.INVENTORY_RELEASE_REQUESTED,
                    OrderStatus.FAILED,
                    "order-orchestrator",
                    "Requesting inventory compensation"
            );
            inventoryClient.release(orderId);
            orderSagaEventService.record(
                    orderId,
                    OrderSagaStep.INVENTORY_RELEASED,
                    OrderStatus.FAILED,
                    "inventory-service",
                    "Inventory released successfully"
            );
        }
    }

    private void recordFailureEvent(
            java.util.UUID orderId,
            OrderStatus orderStatus,
            String message,
            boolean inventoryReserved
    ) {
        OrderSagaStep failedStep = inventoryReserved
                ? OrderSagaStep.PAYMENT_AUTHORIZATION_FAILED
                : OrderSagaStep.INVENTORY_RESERVE_FAILED;

        String serviceName = inventoryReserved ? "payment-service" : "inventory-service";
        orderSagaEventService.record(orderId, failedStep, orderStatus, serviceName, message);
    }
}

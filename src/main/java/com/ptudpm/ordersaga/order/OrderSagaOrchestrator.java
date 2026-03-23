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

    public OrderSagaOrchestrator(
            InventoryService inventoryService,
            PaymentService paymentService,
            OrderLifecycleService orderLifecycleService
    ) {
        this.inventoryService = inventoryService;
        this.paymentService = paymentService;
        this.orderLifecycleService = orderLifecycleService;
    }

    public OrderEntity placeOrder(OrderEntity order, CreateOrderRequest request) {
        boolean inventoryReserved = false;
        boolean paymentAuthorized = false;

        try {
            inventoryService.reserve(order);
            inventoryReserved = true;
            order = orderLifecycleService.markInventoryReserved(order.getId());

            paymentService.authorize(order, request.payment());
            paymentAuthorized = true;
            order = orderLifecycleService.markPaymentAuthorized(order.getId());

            return orderLifecycleService.markCompleted(order.getId());
        } catch (BusinessException exception) {
            compensate(order.getId(), inventoryReserved, paymentAuthorized);
            return orderLifecycleService.markFailed(order.getId(), exception.getMessage());
        } catch (RuntimeException exception) {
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
}

package com.ptudpm.ordersaga.order.service;

import com.ptudpm.ordersaga.order.api.CreateOrderRequest;
import com.ptudpm.ordersaga.order.domain.OrderEntity;
import org.springframework.stereotype.Service;

@Service
public class OrderApplicationService {

    private final OrderLifecycleService orderLifecycleService;
    private final OrderSagaOrchestrator orderSagaOrchestrator;

    public OrderApplicationService(
            OrderLifecycleService orderLifecycleService,
            OrderSagaOrchestrator orderSagaOrchestrator
    ) {
        this.orderLifecycleService = orderLifecycleService;
        this.orderSagaOrchestrator = orderSagaOrchestrator;
    }

    public OrderEntity placeOrder(CreateOrderRequest request) {
        OrderEntity order = orderLifecycleService.createPendingOrder(request);
        return orderSagaOrchestrator.placeOrder(order, request);
    }
}

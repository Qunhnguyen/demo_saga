package com.ptudpm.ordersaga.order.api;

import com.ptudpm.ordersaga.order.OrderApplicationService;
import com.ptudpm.ordersaga.order.OrderMapper;
import com.ptudpm.ordersaga.order.OrderQueryService;
import com.ptudpm.ordersaga.order.OrderSagaEventService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderApplicationService orderApplicationService;
    private final OrderQueryService orderQueryService;
    private final OrderMapper orderMapper;
    private final OrderSagaEventService orderSagaEventService;

    public OrderController(
            OrderApplicationService orderApplicationService,
            OrderQueryService orderQueryService,
            OrderMapper orderMapper,
            OrderSagaEventService orderSagaEventService
    ) {
        this.orderApplicationService = orderApplicationService;
        this.orderQueryService = orderQueryService;
        this.orderMapper = orderMapper;
        this.orderSagaEventService = orderSagaEventService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse placeOrder(@Valid @RequestBody CreateOrderRequest request) {
        var order = orderApplicationService.placeOrder(request);
        return orderMapper.toResponse(order, orderSagaEventService.getTimeline(order.getId()));
    }

    @GetMapping("/{orderId}")
    public OrderResponse getOrder(@PathVariable UUID orderId) {
        var order = orderQueryService.getOrder(orderId);
        return orderMapper.toResponse(order, orderSagaEventService.getTimeline(orderId));
    }
}

package com.ptudpm.ordersaga.order.service;

import com.ptudpm.ordersaga.order.domain.OrderRepository;
import com.ptudpm.ordersaga.order.domain.OrderSagaEventEntity;
import com.ptudpm.ordersaga.order.domain.OrderSagaEventRepository;
import com.ptudpm.ordersaga.order.domain.OrderSagaStep;
import com.ptudpm.ordersaga.order.domain.OrderStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class OrderSagaEventService {

    private final OrderRepository orderRepository;
    private final OrderSagaEventRepository orderSagaEventRepository;

    public OrderSagaEventService(
            OrderRepository orderRepository,
            OrderSagaEventRepository orderSagaEventRepository
    ) {
        this.orderRepository = orderRepository;
        this.orderSagaEventRepository = orderSagaEventRepository;
    }

    @Transactional
    public void record(UUID orderId, OrderSagaStep step, OrderStatus orderStatus, String serviceName, String message) {
        OrderSagaEventEntity event = new OrderSagaEventEntity();
        event.setOrder(orderRepository.getReferenceById(orderId));
        event.setStep(step);
        event.setOrderStatus(orderStatus);
        event.setServiceName(serviceName);
        event.setMessage(message);
        event.setRecordedAt(OffsetDateTime.now());
        orderSagaEventRepository.save(event);
    }

    @Transactional(readOnly = true)
    public List<OrderSagaEventEntity> getTimeline(UUID orderId) {
        return orderSagaEventRepository.findByOrder_IdOrderByRecordedAtAsc(orderId);
    }
}

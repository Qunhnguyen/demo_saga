package com.ptudpm.ordersaga.order.service;

import com.ptudpm.ordersaga.order.api.CreateOrderRequest;
import com.ptudpm.ordersaga.order.client.InventoryClient;
import com.ptudpm.ordersaga.order.client.PaymentClient;
import com.ptudpm.ordersaga.order.common.BusinessException;
import com.ptudpm.ordersaga.order.domain.OrderEntity;
import com.ptudpm.ordersaga.order.domain.OrderItemEntity;
import com.ptudpm.ordersaga.order.domain.OrderSagaStep;
import com.ptudpm.ordersaga.order.domain.OrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OrderSagaOrchestratorTest {

    @Mock
    private InventoryClient inventoryClient;

    @Mock
    private PaymentClient paymentClient;

    @Mock
    private OrderLifecycleService orderLifecycleService;

    @Mock
    private OrderSagaEventService orderSagaEventService;

    @InjectMocks
    private OrderSagaOrchestrator orchestrator;

    private OrderEntity order;
    private CreateOrderRequest request;

    @BeforeEach
    void setUp() {
        order = new OrderEntity();
        order.setId(UUID.randomUUID());
        order.setStatus(OrderStatus.PENDING);
        order.setTotalAmount(BigDecimal.valueOf(100_000));

        OrderItemEntity item = new OrderItemEntity();
        item.setProductCode("SKU-IPHONE-15");
        item.setQuantity(1);
        item.setUnitPrice(BigDecimal.valueOf(100_000));
        order.addItem(item);

        request = new CreateOrderRequest(
                "CUS-001",
                List.of(new CreateOrderRequest.OrderItemRequest("SKU-IPHONE-15", 1, BigDecimal.valueOf(100_000))),
                new CreateOrderRequest.PaymentRequest("CARD", "tok_123")
        );
    }

    @Test
    void shouldCompleteSagaWhenAllStepsSucceed() {
        doAnswer(invocation -> {
            order.setStatus(OrderStatus.INVENTORY_RESERVED);
            return order;
        }).when(orderLifecycleService).markInventoryReserved(order.getId());
        doAnswer(invocation -> {
            order.setStatus(OrderStatus.PAYMENT_AUTHORIZED);
            return order;
        }).when(orderLifecycleService).markPaymentAuthorized(order.getId());
        doAnswer(invocation -> {
            order.setStatus(OrderStatus.COMPLETED);
            return order;
        }).when(orderLifecycleService).markCompleted(order.getId());

        OrderEntity result = orchestrator.placeOrder(order, request);

        assertThat(result).isSameAs(order);
        verify(inventoryClient).reserve(order.getId(), request.items());
        verify(paymentClient).authorize(order.getId(), order.getTotalAmount(), request.payment());
        verify(orderLifecycleService).markCompleted(order.getId());
        verify(orderSagaEventService).record(
                order.getId(),
                OrderSagaStep.INVENTORY_RESERVED,
                OrderStatus.INVENTORY_RESERVED,
                "inventory-service",
                "Inventory reserved successfully"
        );
        verify(orderSagaEventService).record(
                order.getId(),
                OrderSagaStep.PAYMENT_AUTHORIZED,
                OrderStatus.PAYMENT_AUTHORIZED,
                "payment-service",
                "Payment authorized successfully"
        );
        verify(inventoryClient, never()).release(any());
        verify(paymentClient, never()).voidLatestPayment(any());
    }

    @Test
    void shouldCompensateInventoryWhenPaymentFails() {
        doAnswer(invocation -> {
            order.setStatus(OrderStatus.INVENTORY_RESERVED);
            return order;
        }).when(orderLifecycleService).markInventoryReserved(order.getId());
        doAnswer(invocation -> {
            order.setStatus(OrderStatus.FAILED);
            order.setFailureReason("Payment authorization failed");
            return order;
        }).when(orderLifecycleService).markFailed(order.getId(), "Payment authorization failed");
        doThrow(new BusinessException(HttpStatus.PAYMENT_REQUIRED, "Payment authorization failed"))
                .when(paymentClient)
                .authorize(order.getId(), order.getTotalAmount(), request.payment());

        OrderEntity result = orchestrator.placeOrder(order, request);

        assertThat(result).isSameAs(order);
        verify(inventoryClient).reserve(order.getId(), request.items());
        verify(paymentClient).authorize(order.getId(), order.getTotalAmount(), request.payment());
        verify(inventoryClient).release(order.getId());
        verify(paymentClient, never()).voidLatestPayment(order.getId());
        verify(orderSagaEventService).record(
                order.getId(),
                OrderSagaStep.PAYMENT_AUTHORIZATION_FAILED,
                OrderStatus.INVENTORY_RESERVED,
                "payment-service",
                "Payment authorization failed"
        );
        verify(orderSagaEventService).record(
                order.getId(),
                OrderSagaStep.INVENTORY_RELEASE_REQUESTED,
                OrderStatus.FAILED,
                "order-orchestrator",
                "Requesting inventory compensation"
        );
        verify(orderSagaEventService).record(
                order.getId(),
                OrderSagaStep.INVENTORY_RELEASED,
                OrderStatus.FAILED,
                "inventory-service",
                "Inventory released successfully"
        );
        verify(orderLifecycleService).markFailed(order.getId(), "Payment authorization failed");
    }
}

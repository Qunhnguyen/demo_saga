package com.ptudpm.ordersaga.order;

import com.ptudpm.ordersaga.common.BusinessException;
import com.ptudpm.ordersaga.inventory.InventoryService;
import com.ptudpm.ordersaga.order.api.CreateOrderRequest;
import com.ptudpm.ordersaga.payment.PaymentService;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderSagaOrchestratorTest {

    @Mock
    private InventoryService inventoryService;

    @Mock
    private PaymentService paymentService;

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
        when(orderLifecycleService.markInventoryReserved(order.getId())).thenReturn(order);
        when(orderLifecycleService.markPaymentAuthorized(order.getId())).thenReturn(order);
        when(orderLifecycleService.markCompleted(order.getId())).thenReturn(order);

        OrderEntity result = orchestrator.placeOrder(order, request);

        assertThat(result).isSameAs(order);
        verify(inventoryService).reserve(order);
        verify(paymentService).authorize(order, request.payment());
        verify(orderLifecycleService).markCompleted(order.getId());
        verify(inventoryService, never()).release(any());
        verify(paymentService, never()).voidLatestPayment(any());
    }

    @Test
    void shouldCompensateInventoryWhenPaymentFails() {
        when(orderLifecycleService.markInventoryReserved(order.getId())).thenReturn(order);
        when(orderLifecycleService.markFailed(order.getId(), "Payment authorization failed")).thenReturn(order);
        doThrow(new BusinessException(HttpStatus.PAYMENT_REQUIRED, "Payment authorization failed"))
                .when(paymentService)
                .authorize(order, request.payment());

        OrderEntity result = orchestrator.placeOrder(order, request);

        assertThat(result).isSameAs(order);
        verify(inventoryService).reserve(order);
        verify(paymentService).authorize(order, request.payment());
        verify(inventoryService).release(order.getId());
        verify(paymentService, never()).voidLatestPayment(order.getId());
        verify(orderLifecycleService).markFailed(order.getId(), "Payment authorization failed");
    }
}

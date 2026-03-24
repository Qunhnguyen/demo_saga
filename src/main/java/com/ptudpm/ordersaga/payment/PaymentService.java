package com.ptudpm.ordersaga.payment;

import com.ptudpm.ordersaga.common.BusinessException;
import com.ptudpm.ordersaga.order.OrderEntity;
import com.ptudpm.ordersaga.order.OrderSagaEventService;
import com.ptudpm.ordersaga.order.OrderSagaStep;
import com.ptudpm.ordersaga.order.OrderStatus;
import com.ptudpm.ordersaga.order.api.CreateOrderRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderSagaEventService orderSagaEventService;

    public PaymentService(PaymentRepository paymentRepository, OrderSagaEventService orderSagaEventService) {
        this.paymentRepository = paymentRepository;
        this.orderSagaEventService = orderSagaEventService;
    }

    @Transactional
    public void authorize(OrderEntity order, CreateOrderRequest.PaymentRequest paymentRequest) {
        if (paymentRequest.sourceRef().toUpperCase(Locale.ROOT).startsWith("FAIL")) {
            orderSagaEventService.record(
                    order.getId(),
                    OrderSagaStep.PAYMENT_AUTHORIZATION_FAILED,
                    order.getStatus(),
                    "payment-service",
                    "Payment authorization rejected for sourceRef: " + paymentRequest.sourceRef()
            );
            throw new BusinessException(HttpStatus.PAYMENT_REQUIRED, "Payment authorization failed");
        }

        PaymentEntity payment = new PaymentEntity();
        payment.setOrderId(order.getId());
        payment.setAmount(order.getTotalAmount());
        payment.setPaymentMethod(paymentRequest.method());
        payment.setSourceRef(paymentRequest.sourceRef());
        payment.setStatus(PaymentStatus.AUTHORIZED);
        payment.setProcessedAt(OffsetDateTime.now());

        paymentRepository.save(payment);
        orderSagaEventService.record(
                order.getId(),
                OrderSagaStep.PAYMENT_AUTHORIZED,
                OrderStatus.PAYMENT_AUTHORIZED,
                "payment-service",
                "Payment authorized successfully"
        );
    }

    @Transactional
    public void voidLatestPayment(UUID orderId) {
        orderSagaEventService.record(
                orderId,
                OrderSagaStep.PAYMENT_VOID_REQUESTED,
                OrderStatus.FAILED,
                "payment-service",
                "Compensation started: voiding authorized payment"
        );
        paymentRepository.findTopByOrderIdOrderByProcessedAtDesc(orderId)
                .filter(payment -> payment.getStatus() == PaymentStatus.AUTHORIZED)
                .ifPresent(payment -> {
                    payment.setStatus(PaymentStatus.VOIDED);
                    payment.setProcessedAt(OffsetDateTime.now());
                    paymentRepository.save(payment);
                });
        orderSagaEventService.record(
                orderId,
                OrderSagaStep.PAYMENT_VOIDED,
                OrderStatus.FAILED,
                "payment-service",
                "Payment voided successfully"
        );
    }
}

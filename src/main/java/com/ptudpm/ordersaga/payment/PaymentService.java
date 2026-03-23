package com.ptudpm.ordersaga.payment;

import com.ptudpm.ordersaga.common.BusinessException;
import com.ptudpm.ordersaga.order.OrderEntity;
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

    public PaymentService(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public void authorize(OrderEntity order, CreateOrderRequest.PaymentRequest paymentRequest) {
        if (paymentRequest.sourceRef().toUpperCase(Locale.ROOT).startsWith("FAIL")) {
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
    }

    @Transactional
    public void voidLatestPayment(UUID orderId) {
        paymentRepository.findTopByOrderIdOrderByProcessedAtDesc(orderId)
                .filter(payment -> payment.getStatus() == PaymentStatus.AUTHORIZED)
                .ifPresent(payment -> {
                    payment.setStatus(PaymentStatus.VOIDED);
                    payment.setProcessedAt(OffsetDateTime.now());
                    paymentRepository.save(payment);
                });
    }
}

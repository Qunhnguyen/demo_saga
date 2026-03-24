package com.ptudpm.ordersaga.payment.service;

import com.ptudpm.ordersaga.payment.api.AuthorizePaymentRequest;
import com.ptudpm.ordersaga.payment.api.PaymentResponse;
import com.ptudpm.ordersaga.payment.common.BusinessException;
import com.ptudpm.ordersaga.payment.domain.PaymentEntity;
import com.ptudpm.ordersaga.payment.domain.PaymentRepository;
import com.ptudpm.ordersaga.payment.domain.PaymentStatus;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class PaymentApplicationService {

    private final PaymentRepository paymentRepository;

    public PaymentApplicationService(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public PaymentResponse authorize(AuthorizePaymentRequest request) {
        if (request.sourceRef().toUpperCase(Locale.ROOT).startsWith("FAIL")) {
            throw new BusinessException(HttpStatus.PAYMENT_REQUIRED, "Payment authorization failed");
        }

        PaymentEntity payment = new PaymentEntity();
        payment.setOrderId(request.orderId());
        payment.setAmount(request.amount());
        payment.setPaymentMethod(request.method());
        payment.setSourceRef(request.sourceRef());
        payment.setStatus(PaymentStatus.AUTHORIZED);
        payment.setProcessedAt(OffsetDateTime.now());

        return toResponse(paymentRepository.save(payment));
    }

    @Transactional
    public PaymentResponse voidLatestPayment(UUID orderId) {
        PaymentEntity payment = paymentRepository.findTopByOrderIdOrderByProcessedAtDesc(orderId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Authorized payment not found for order: " + orderId));

        payment.setStatus(PaymentStatus.VOIDED);
        payment.setProcessedAt(OffsetDateTime.now());
        return toResponse(paymentRepository.save(payment));
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsByOrderId(UUID orderId) {
        return paymentRepository.findByOrderIdOrderByProcessedAtAsc(orderId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private PaymentResponse toResponse(PaymentEntity payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getOrderId(),
                payment.getAmount(),
                payment.getPaymentMethod(),
                payment.getSourceRef(),
                payment.getStatus(),
                payment.getProcessedAt()
        );
    }
}

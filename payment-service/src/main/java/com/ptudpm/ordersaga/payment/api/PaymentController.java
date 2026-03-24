package com.ptudpm.ordersaga.payment.api;

import com.ptudpm.ordersaga.payment.service.PaymentApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentApplicationService paymentApplicationService;

    public PaymentController(PaymentApplicationService paymentApplicationService) {
        this.paymentApplicationService = paymentApplicationService;
    }

    @PostMapping("/authorizations")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse authorize(@Valid @RequestBody AuthorizePaymentRequest request) {
        return paymentApplicationService.authorize(request);
    }

    @PostMapping("/{orderId}/void")
    public PaymentResponse voidLatestPayment(@PathVariable UUID orderId) {
        return paymentApplicationService.voidLatestPayment(orderId);
    }

    @GetMapping("/orders/{orderId}")
    public List<PaymentResponse> getPaymentsByOrderId(@PathVariable UUID orderId) {
        return paymentApplicationService.getPaymentsByOrderId(orderId);
    }
}

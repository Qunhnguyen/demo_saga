package com.ptudpm.ordersaga.order.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ptudpm.ordersaga.order.api.CreateOrderRequest;
import com.ptudpm.ordersaga.order.common.ApiErrorResponse;
import com.ptudpm.ordersaga.order.common.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.UUID;

@Component
public class PaymentClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public PaymentClient(
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper,
            @Value("${services.payment.base-url}") String paymentBaseUrl
    ) {
        this.restClient = restClientBuilder.baseUrl(paymentBaseUrl).build();
        this.objectMapper = objectMapper;
    }

    public void authorize(UUID orderId, BigDecimal amount, CreateOrderRequest.PaymentRequest paymentRequest) {
        try {
            restClient.post()
                    .uri("/api/payments/authorizations")
                    .body(new AuthorizePaymentRequest(
                            orderId,
                            amount,
                            paymentRequest.method(),
                            paymentRequest.sourceRef()
                    ))
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpStatusCodeException exception) {
            throw toBusinessException(exception, HttpStatus.BAD_GATEWAY, "Payment authorization failed");
        }
    }

    public void voidLatestPayment(UUID orderId) {
        try {
            restClient.post()
                    .uri("/api/payments/{orderId}/void", orderId)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpStatusCodeException exception) {
            throw toBusinessException(exception, HttpStatus.BAD_GATEWAY, "Payment void failed");
        }
    }

    private BusinessException toBusinessException(
            HttpStatusCodeException exception,
            HttpStatus fallbackStatus,
            String fallbackMessage
    ) {
        try {
            ApiErrorResponse error = objectMapper.readValue(exception.getResponseBodyAsByteArray(), ApiErrorResponse.class);
            HttpStatus status = HttpStatus.resolve(error.status());
            return new BusinessException(status != null ? status : fallbackStatus, error.message());
        } catch (IOException ignored) {
            return new BusinessException(fallbackStatus, fallbackMessage);
        }
    }

    private record AuthorizePaymentRequest(
            UUID orderId,
            BigDecimal amount,
            String method,
            String sourceRef
    ) {
    }
}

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
import java.util.List;
import java.util.UUID;

@Component
public class InventoryClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public InventoryClient(
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper,
            @Value("${services.inventory.base-url}") String inventoryBaseUrl
    ) {
        this.restClient = restClientBuilder.baseUrl(inventoryBaseUrl).build();
        this.objectMapper = objectMapper;
    }

    public void reserve(UUID orderId, List<CreateOrderRequest.OrderItemRequest> items) {
        try {
            restClient.post()
                    .uri("/api/inventory/reservations")
                    .body(new ReserveInventoryRequest(
                            orderId,
                            items.stream()
                                    .map(item -> new ReserveInventoryItem(item.productCode(), item.quantity()))
                                    .toList()
                    ))
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpStatusCodeException exception) {
            throw toBusinessException(exception, HttpStatus.BAD_GATEWAY, "Inventory reservation failed");
        }
    }

    public void release(UUID orderId) {
        try {
            restClient.post()
                    .uri("/api/inventory/reservations/{orderId}/release", orderId)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpStatusCodeException exception) {
            throw toBusinessException(exception, HttpStatus.BAD_GATEWAY, "Inventory release failed");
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

    private record ReserveInventoryRequest(
            UUID orderId,
            List<ReserveInventoryItem> items
    ) {
    }

    private record ReserveInventoryItem(
            String productCode,
            Integer quantity
    ) {
    }
}

package com.ptudpm.ordersaga.inventory.service;

import com.ptudpm.ordersaga.inventory.api.InventoryProductResponse;
import com.ptudpm.ordersaga.inventory.api.ReserveInventoryRequest;
import com.ptudpm.ordersaga.inventory.common.BusinessException;
import com.ptudpm.ordersaga.inventory.domain.InventoryReservationEntity;
import com.ptudpm.ordersaga.inventory.domain.InventoryReservationRepository;
import com.ptudpm.ordersaga.inventory.domain.ProductInventoryEntity;
import com.ptudpm.ordersaga.inventory.domain.ProductInventoryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class InventoryReservationService {

    private final ProductInventoryRepository productInventoryRepository;
    private final InventoryReservationRepository inventoryReservationRepository;

    public InventoryReservationService(
            ProductInventoryRepository productInventoryRepository,
            InventoryReservationRepository inventoryReservationRepository
    ) {
        this.productInventoryRepository = productInventoryRepository;
        this.inventoryReservationRepository = inventoryReservationRepository;
    }

    @Transactional
    public void reserve(ReserveInventoryRequest request) {
        if (!inventoryReservationRepository.findByOrderId(request.orderId()).isEmpty()) {
            return;
        }

        for (ReserveInventoryRequest.ReserveInventoryItemRequest item : request.items()) {
            ProductInventoryEntity inventory = productInventoryRepository.findByProductCode(item.productCode())
                    .orElseThrow(() -> new BusinessException(
                            HttpStatus.BAD_REQUEST,
                            "Product not found in inventory: " + item.productCode()
                    ));

            if (inventory.getAvailableQuantity() < item.quantity()) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "Insufficient stock for product: " + item.productCode()
                );
            }

            inventory.setAvailableQuantity(inventory.getAvailableQuantity() - item.quantity());
            productInventoryRepository.save(inventory);

            InventoryReservationEntity reservation = new InventoryReservationEntity();
            reservation.setInventory(inventory);
            reservation.setOrderId(request.orderId());
            reservation.setQuantity(item.quantity());
            reservation.setReservedAt(OffsetDateTime.now());
            inventoryReservationRepository.save(reservation);
        }
    }

    @Transactional
    public void release(UUID orderId) {
        List<InventoryReservationEntity> reservations = inventoryReservationRepository.findByOrderId(orderId);
        if (reservations.isEmpty()) {
            return;
        }

        for (InventoryReservationEntity reservation : reservations) {
            ProductInventoryEntity inventory = reservation.getInventory();
            inventory.setAvailableQuantity(inventory.getAvailableQuantity() + reservation.getQuantity());
            productInventoryRepository.save(inventory);
        }

        inventoryReservationRepository.deleteAll(reservations);
    }

    @Transactional(readOnly = true)
    public List<InventoryProductResponse> getProducts() {
        return productInventoryRepository.findAll()
                .stream()
                .map(product -> new InventoryProductResponse(
                        product.getProductCode(),
                        product.getProductName(),
                        product.getAvailableQuantity()
                ))
                .toList();
    }
}

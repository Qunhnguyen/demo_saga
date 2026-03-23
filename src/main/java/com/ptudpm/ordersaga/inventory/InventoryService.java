package com.ptudpm.ordersaga.inventory;

import com.ptudpm.ordersaga.common.BusinessException;
import com.ptudpm.ordersaga.order.OrderEntity;
import com.ptudpm.ordersaga.order.OrderItemEntity;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class InventoryService {

    private final ProductInventoryRepository productInventoryRepository;
    private final InventoryReservationRepository inventoryReservationRepository;

    public InventoryService(
            ProductInventoryRepository productInventoryRepository,
            InventoryReservationRepository inventoryReservationRepository
    ) {
        this.productInventoryRepository = productInventoryRepository;
        this.inventoryReservationRepository = inventoryReservationRepository;
    }

    @Transactional
    public void reserve(OrderEntity order) {
        for (OrderItemEntity item : order.getItems()) {
            ProductInventoryEntity inventory = productInventoryRepository.findByProductCode(item.getProductCode())
                    .orElseThrow(() -> new BusinessException(
                            HttpStatus.BAD_REQUEST,
                            "Product not found in inventory: " + item.getProductCode()
                    ));

            if (inventory.getAvailableQuantity() < item.getQuantity()) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "Insufficient stock for product: " + item.getProductCode()
                );
            }

            inventory.setAvailableQuantity(inventory.getAvailableQuantity() - item.getQuantity());

            InventoryReservationEntity reservation = new InventoryReservationEntity();
            reservation.setInventory(inventory);
            reservation.setOrderId(order.getId());
            reservation.setQuantity(item.getQuantity());
            reservation.setReservedAt(OffsetDateTime.now());

            productInventoryRepository.save(inventory);
            inventoryReservationRepository.save(reservation);
        }
    }

    @Transactional
    public void release(UUID orderId) {
        List<InventoryReservationEntity> reservations = inventoryReservationRepository.findByOrderId(orderId);
        for (InventoryReservationEntity reservation : reservations) {
            ProductInventoryEntity inventory = reservation.getInventory();
            inventory.setAvailableQuantity(inventory.getAvailableQuantity() + reservation.getQuantity());
            productInventoryRepository.save(inventory);
        }
        inventoryReservationRepository.deleteAll(reservations);
    }
}

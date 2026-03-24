package com.ptudpm.ordersaga.inventory;

import com.ptudpm.ordersaga.common.BusinessException;
import com.ptudpm.ordersaga.order.OrderEntity;
import com.ptudpm.ordersaga.order.OrderItemEntity;
import com.ptudpm.ordersaga.order.OrderSagaEventService;
import com.ptudpm.ordersaga.order.OrderSagaStep;
import com.ptudpm.ordersaga.order.OrderStatus;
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
    private final OrderSagaEventService orderSagaEventService;

    public InventoryService(
            ProductInventoryRepository productInventoryRepository,
            InventoryReservationRepository inventoryReservationRepository,
            OrderSagaEventService orderSagaEventService
    ) {
        this.productInventoryRepository = productInventoryRepository;
        this.inventoryReservationRepository = inventoryReservationRepository;
        this.orderSagaEventService = orderSagaEventService;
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

        orderSagaEventService.record(
                order.getId(),
                OrderSagaStep.INVENTORY_RESERVED,
                OrderStatus.INVENTORY_RESERVED,
                "inventory-service",
                "Inventory reserved successfully"
        );
    }

    @Transactional
    public void release(UUID orderId) {
        orderSagaEventService.record(
                orderId,
                OrderSagaStep.INVENTORY_RELEASE_REQUESTED,
                OrderStatus.FAILED,
                "inventory-service",
                "Compensation started: releasing reserved inventory"
        );

        List<InventoryReservationEntity> reservations = inventoryReservationRepository.findByOrderId(orderId);
        for (InventoryReservationEntity reservation : reservations) {
            ProductInventoryEntity inventory = reservation.getInventory();
            inventory.setAvailableQuantity(inventory.getAvailableQuantity() + reservation.getQuantity());
            productInventoryRepository.save(inventory);
        }
        inventoryReservationRepository.deleteAll(reservations);

        orderSagaEventService.record(
                orderId,
                OrderSagaStep.INVENTORY_RELEASED,
                OrderStatus.FAILED,
                "inventory-service",
                "Inventory released successfully"
        );
    }
}

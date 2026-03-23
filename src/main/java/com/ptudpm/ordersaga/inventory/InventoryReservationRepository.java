package com.ptudpm.ordersaga.inventory;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface InventoryReservationRepository extends JpaRepository<InventoryReservationEntity, UUID> {

    List<InventoryReservationEntity> findByOrderId(UUID orderId);
}

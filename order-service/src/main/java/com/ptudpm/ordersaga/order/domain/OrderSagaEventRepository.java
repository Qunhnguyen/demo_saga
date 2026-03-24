package com.ptudpm.ordersaga.order.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface OrderSagaEventRepository extends JpaRepository<OrderSagaEventEntity, UUID> {
    List<OrderSagaEventEntity> findByOrder_IdOrderByRecordedAtAsc(UUID orderId);
}

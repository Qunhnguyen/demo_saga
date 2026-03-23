package com.ptudpm.ordersaga.payment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<PaymentEntity, UUID> {

    Optional<PaymentEntity> findTopByOrderIdOrderByProcessedAtDesc(UUID orderId);
}

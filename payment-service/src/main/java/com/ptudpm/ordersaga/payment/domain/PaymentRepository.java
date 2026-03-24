package com.ptudpm.ordersaga.payment.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<PaymentEntity, UUID> {

    Optional<PaymentEntity> findTopByOrderIdOrderByProcessedAtDesc(UUID orderId);

    List<PaymentEntity> findByOrderIdOrderByProcessedAtAsc(UUID orderId);
}

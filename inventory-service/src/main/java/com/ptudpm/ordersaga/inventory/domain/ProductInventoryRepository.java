package com.ptudpm.ordersaga.inventory.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ProductInventoryRepository extends JpaRepository<ProductInventoryEntity, UUID> {

    Optional<ProductInventoryEntity> findByProductCode(String productCode);
}

package com.ptudpm.ordersaga.inventory.api;

import com.ptudpm.ordersaga.inventory.service.InventoryReservationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryReservationService inventoryReservationService;

    public InventoryController(InventoryReservationService inventoryReservationService) {
        this.inventoryReservationService = inventoryReservationService;
    }

    @PostMapping("/reservations")
    @ResponseStatus(HttpStatus.CREATED)
    public void reserve(@Valid @RequestBody ReserveInventoryRequest request) {
        inventoryReservationService.reserve(request);
    }

    @PostMapping("/reservations/{orderId}/release")
    @ResponseStatus(HttpStatus.OK)
    public void release(@PathVariable UUID orderId) {
        inventoryReservationService.release(orderId);
    }

    @GetMapping("/products")
    public List<InventoryProductResponse> getProducts() {
        return inventoryReservationService.getProducts();
    }
}

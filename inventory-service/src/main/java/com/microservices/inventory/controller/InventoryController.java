package com.microservices.inventory.controller;

import com.microservices.inventory.dto.ProductRequest;
import com.microservices.inventory.dto.ProductResponse;
import com.microservices.inventory.dto.StockUpdateRequest;
import com.microservices.inventory.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    /**
     * GET /inventory/check/{productId}?quantity=N
     * Chamado pelo order-service via Feign para verificar disponibilidade.
     */
    @GetMapping("/check/{productId}")
    public ResponseEntity<Boolean> checkStock(@PathVariable Long productId,
                                               @RequestParam Integer quantity) {
        log.info("GET /inventory/check/{} quantity={}", productId, quantity);
        return ResponseEntity.ok(inventoryService.checkStock(productId, quantity));
    }

    /**
     * POST /inventory/products — Cadastra produto com estoque inicial.
     */
    @PostMapping("/products")
    public ResponseEntity<ProductResponse> registerProduct(@RequestBody ProductRequest request) {
        log.info("POST /inventory/products — produto={}", request.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(inventoryService.registerProduct(request));
    }

    /**
     * PUT /inventory/stock/{productId} — Atualiza quantidade em estoque.
     */
    @PutMapping("/stock/{productId}")
    public ResponseEntity<ProductResponse> updateStock(@PathVariable Long productId,
                                                        @RequestBody StockUpdateRequest request) {
        log.info("PUT /inventory/stock/{} — quantidade={}", productId, request.getQuantity());
        return ResponseEntity.ok(inventoryService.updateStock(productId, request));
    }
}

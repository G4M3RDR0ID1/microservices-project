package com.microservices.order.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Feign Client para comunicação com o inventory-service.
 * A URL é configurada via application.yml para facilitar mudanças de ambiente.
 */
@FeignClient(name = "inventory-client", url = "${services.inventory.url}")
public interface InventoryClient {

    @GetMapping("/inventory/check/{productId}")
    Boolean checkStock(@PathVariable("productId") Long productId,
                       @RequestParam("quantity") Integer quantity);
}

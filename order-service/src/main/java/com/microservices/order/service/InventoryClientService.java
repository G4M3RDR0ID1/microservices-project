package com.microservices.order.service;

import com.microservices.order.client.InventoryClient;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Service bean separado para chamar o InventoryClient com Circuit Breaker.
 *
 * IMPORTANTE: O @CircuitBreaker do Resilience4j funciona via Spring AOP (proxy).
 * Por isso as chamadas com fallback ficam em um bean separado do OrderService —
 * se estivessem no mesmo bean (auto-invocação), o proxy seria ignorado e o
 * circuit breaker nunca seria acionado.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryClientService {

    private final InventoryClient inventoryClient;

    /**
     * Verifica disponibilidade de estoque com Circuit Breaker.
     * Fallback: retorna false (produto indisponível) se o inventory-service estiver fora do ar.
     */
    @CircuitBreaker(name = "inventory-service", fallbackMethod = "inventoryFallback")
    public Boolean checkStock(Long productId, Integer quantity) {
        log.info("[inventory-service] Verificando estoque — produtoId={}, quantidade={}", productId, quantity);
        Boolean result = inventoryClient.checkStock(productId, quantity);
        log.info("[inventory-service] Resposta do estoque — produtoId={}, disponível={}", productId, result);
        return result;
    }

    /**
     * Fallback acionado quando o circuit breaker está OPEN ou ocorre uma exceção.
     * Retorna false para que o OrderService trate como estoque insuficiente.
     */
    public Boolean inventoryFallback(Long productId, Integer quantity, Throwable t) {
        log.error("[Circuit Breaker ABERTO] inventory-service indisponível — produtoId={}, erro: {}",
                productId, t.getMessage());
        return false;
    }
}

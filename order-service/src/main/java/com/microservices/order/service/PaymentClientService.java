package com.microservices.order.service;

import com.microservices.order.client.PaymentClient;
import com.microservices.order.client.dto.PaymentRequest;
import com.microservices.order.client.dto.PaymentResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Service bean separado para chamar o PaymentClient com Circuit Breaker.
 * Mesmo motivo do InventoryClientService — evita auto-invocação no Spring AOP.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentClientService {

    private final PaymentClient paymentClient;

    /**
     * Processa pagamento com Circuit Breaker.
     * Fallback: retorna PaymentResponse com status FAILED se o payment-service estiver fora do ar.
     */
    @CircuitBreaker(name = "payment-service", fallbackMethod = "paymentFallback")
    public PaymentResponse processPayment(PaymentRequest request) {
        log.info("[payment-service] Processando pagamento — orderId={}, valor={}", request.getOrderId(), request.getAmount());
        PaymentResponse response = paymentClient.processPayment(request);
        log.info("[payment-service] Resposta do pagamento — orderId={}, status={}", request.getOrderId(), response.getStatus());
        return response;
    }

    /**
     * Fallback acionado quando o circuit breaker está OPEN ou ocorre uma exceção.
     * Retorna PaymentResponse com status FAILED para que o OrderService cancele o pedido.
     */
    public PaymentResponse paymentFallback(PaymentRequest request, Throwable t) {
        log.error("[Circuit Breaker ABERTO] payment-service indisponível — orderId={}, erro: {}",
                request.getOrderId(), t.getMessage());
        return PaymentResponse.builder()
                .orderId(request.getOrderId())
                .status("FAILED")
                .amount(request.getAmount())
                .message("Serviço de pagamento temporariamente indisponível. Tente novamente mais tarde.")
                .build();
    }
}

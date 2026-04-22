package com.microservices.order.service;

import com.microservices.order.client.NotificationClient;
import com.microservices.order.client.dto.NotificationRequest;
import com.microservices.order.client.dto.NotificationResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Service bean separado para chamar o NotificationClient com Circuit Breaker.
 * A notificação é não-crítica: falha silenciosa não cancela o pedido.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationClientService {

    private final NotificationClient notificationClient;

    /**
     * Envia notificação com Circuit Breaker.
     * Fallback: falha silenciosa — loga o erro mas não interrompe o fluxo do pedido.
     */
    @CircuitBreaker(name = "notification-service", fallbackMethod = "notificationFallback")
    public NotificationResponse sendNotification(NotificationRequest request) {
        log.info("[notification-service] Enviando notificação — orderId={}, tipo={}", request.getOrderId(), request.getType());
        NotificationResponse response = notificationClient.sendNotification(request);
        log.info("[notification-service] Notificação enviada — orderId={}, notificationId={}", request.getOrderId(), response.getNotificationId());
        return response;
    }

    /**
     * Fallback silencioso: a notificação é não-crítica.
     * O pedido já foi confirmado; o cliente será notificado por outro meio ou retry posterior.
     */
    public NotificationResponse notificationFallback(NotificationRequest request, Throwable t) {
        log.warn("[Circuit Breaker ABERTO] notification-service indisponível (falha silenciosa) — orderId={}, erro: {}",
                request.getOrderId(), t.getMessage());
        return NotificationResponse.builder()
                .orderId(request.getOrderId())
                .status("FAILED")
                .message("Notificação não pôde ser enviada. O pedido foi confirmado com sucesso.")
                .build();
    }
}

package com.microservices.notification.controller;

import com.microservices.notification.dto.NotificationRequest;
import com.microservices.notification.dto.NotificationResponse;
import com.microservices.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    /**
     * POST /notifications/send — Chamado pelo order-service via Feign.
     */
    @PostMapping("/send")
    public ResponseEntity<NotificationResponse> sendNotification(@RequestBody NotificationRequest request) {
        log.info("POST /notifications/send — orderId={}", request.getOrderId());
        return ResponseEntity.ok(notificationService.sendNotification(request));
    }

    /**
     * GET /notifications/{orderId} — Busca notificações por pedido.
     */
    @GetMapping("/{orderId}")
    public ResponseEntity<List<NotificationResponse>> getNotificationsByOrderId(@PathVariable Long orderId) {
        log.info("GET /notifications/{}", orderId);
        return ResponseEntity.ok(notificationService.getNotificationsByOrderId(orderId));
    }
}

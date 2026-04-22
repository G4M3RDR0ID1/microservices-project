package com.microservices.notification.service;

import com.microservices.notification.dto.NotificationRequest;
import com.microservices.notification.dto.NotificationResponse;
import com.microservices.notification.entity.Notification;
import com.microservices.notification.entity.NotificationStatus;
import com.microservices.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    @Transactional
    public NotificationResponse sendNotification(NotificationRequest request) {
        log.info("Recebendo notificação — orderId={}, tipo={}, cliente={}",
                request.getOrderId(), request.getType(), request.getCustomerId());

        Notification notification = Notification.builder()
                .orderId(request.getOrderId())
                .customerId(request.getCustomerId())
                .type(request.getType())
                .message(request.getMessage())
                .status(NotificationStatus.SENT)
                .build();
        notification = notificationRepository.save(notification);

        // Simulação de envio de notificação (e-mail, push, SMS etc.)
        log.info("Notificação ENVIADA — id={}, orderId={}, mensagem: {}",
                notification.getId(), notification.getOrderId(), notification.getMessage());

        return toResponse(notification);
    }

    public List<NotificationResponse> getNotificationsByOrderId(Long orderId) {
        return notificationRepository.findByOrderId(orderId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private NotificationResponse toResponse(Notification notification) {
        return NotificationResponse.builder()
                .notificationId(notification.getId())
                .orderId(notification.getOrderId())
                .customerId(notification.getCustomerId())
                .type(notification.getType())
                .message(notification.getMessage())
                .status(notification.getStatus())
                .sentAt(notification.getSentAt())
                .build();
    }
}

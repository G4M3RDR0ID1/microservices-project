package com.microservices.notification.dto;

import com.microservices.notification.entity.NotificationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponse {
    private Long notificationId;
    private Long orderId;
    private String customerId;
    private String type;
    private String message;
    private NotificationStatus status;
    private LocalDateTime sentAt;
}

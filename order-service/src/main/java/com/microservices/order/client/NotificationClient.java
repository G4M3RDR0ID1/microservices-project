package com.microservices.order.client;

import com.microservices.order.client.dto.NotificationRequest;
import com.microservices.order.client.dto.NotificationResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Feign Client para comunicação com o notification-service.
 */
@FeignClient(name = "notification-client", url = "${services.notification.url}")
public interface NotificationClient {

    @PostMapping("/notifications/send")
    NotificationResponse sendNotification(@RequestBody NotificationRequest request);
}

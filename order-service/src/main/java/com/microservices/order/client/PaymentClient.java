package com.microservices.order.client;

import com.microservices.order.client.dto.PaymentRequest;
import com.microservices.order.client.dto.PaymentResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Feign Client para comunicação com o payment-service.
 */
@FeignClient(name = "payment-client", url = "${services.payment.url}")
public interface PaymentClient {

    @PostMapping("/payments/process")
    PaymentResponse processPayment(@RequestBody PaymentRequest request);
}

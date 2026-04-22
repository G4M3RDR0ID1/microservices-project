package com.microservices.payment.controller;

import com.microservices.payment.dto.PaymentRequest;
import com.microservices.payment.dto.PaymentResponse;
import com.microservices.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    /**
     * POST /payments/process — Chamado pelo order-service via Feign.
     */
    @PostMapping("/process")
    public ResponseEntity<PaymentResponse> processPayment(@RequestBody PaymentRequest request) {
        log.info("POST /payments/process — orderId={}", request.getOrderId());
        return ResponseEntity.ok(paymentService.processPayment(request));
    }

    /**
     * GET /payments/{orderId} — Busca pagamento por pedido.
     */
    @GetMapping("/{orderId}")
    public ResponseEntity<PaymentResponse> getPaymentByOrderId(@PathVariable Long orderId) {
        log.info("GET /payments/{}", orderId);
        return ResponseEntity.ok(paymentService.getPaymentByOrderId(orderId));
    }
}

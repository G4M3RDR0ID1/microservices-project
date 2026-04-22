package com.microservices.payment.service;

import com.microservices.payment.dto.PaymentRequest;
import com.microservices.payment.dto.PaymentResponse;
import com.microservices.payment.entity.Payment;
import com.microservices.payment.entity.PaymentStatus;
import com.microservices.payment.entity.Transaction;
import com.microservices.payment.repository.PaymentRepository;
import com.microservices.payment.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final TransactionRepository transactionRepository;

    /**
     * Processa o pagamento de um pedido.
     * Simulação: aprova pagamentos com valor > 0.
     */
    @Transactional
    public PaymentResponse processPayment(PaymentRequest request) {
        log.info("Processando pagamento — orderId={}, valor={}", request.getOrderId(), request.getAmount());

        Payment payment = Payment.builder()
                .orderId(request.getOrderId())
                .customerId(request.getCustomerId())
                .amount(request.getAmount())
                .status(PaymentStatus.PENDING)
                .transactions(new ArrayList<>())
                .build();
        payment = paymentRepository.save(payment);

        // Simulação de processamento: aprova se amount > 0
        boolean approved = request.getAmount() != null && request.getAmount().signum() > 0;

        Transaction transaction = Transaction.builder()
                .payment(payment)
                .type("CREDIT_CARD")
                .amount(request.getAmount())
                .status(approved ? PaymentStatus.APPROVED : PaymentStatus.FAILED)
                .build();
        transactionRepository.save(transaction);

        payment.setStatus(approved ? PaymentStatus.APPROVED : PaymentStatus.FAILED);
        payment.setMessage(approved ? "Pagamento aprovado com sucesso" : "Pagamento recusado");
        payment = paymentRepository.save(payment);

        log.info("Pagamento processado — paymentId={}, orderId={}, status={}",
                payment.getId(), request.getOrderId(), payment.getStatus());

        return PaymentResponse.builder()
                .paymentId(payment.getId())
                .orderId(request.getOrderId())
                .status(payment.getStatus().name())
                .amount(request.getAmount())
                .message(payment.getMessage())
                .processedAt(payment.getCreatedAt())
                .build();
    }

    public PaymentResponse getPaymentByOrderId(Long orderId) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new RuntimeException("Pagamento não encontrado para orderId=" + orderId));

        return PaymentResponse.builder()
                .paymentId(payment.getId())
                .orderId(payment.getOrderId())
                .status(payment.getStatus().name())
                .amount(payment.getAmount())
                .message(payment.getMessage())
                .processedAt(payment.getCreatedAt())
                .build();
    }
}

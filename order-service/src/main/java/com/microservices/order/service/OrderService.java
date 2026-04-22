package com.microservices.order.service;

import com.microservices.order.client.dto.NotificationRequest;
import com.microservices.order.client.dto.PaymentRequest;
import com.microservices.order.client.dto.PaymentResponse;
import com.microservices.order.dto.OrderItemRequest;
import com.microservices.order.dto.OrderItemResponse;
import com.microservices.order.dto.OrderRequest;
import com.microservices.order.dto.OrderResponse;
import com.microservices.order.entity.Order;
import com.microservices.order.entity.OrderItem;
import com.microservices.order.entity.OrderStatus;
import com.microservices.order.exception.InsufficientStockException;
import com.microservices.order.exception.OrderNotFoundException;
import com.microservices.order.exception.PaymentProcessingException;
import com.microservices.order.repository.OrderRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final InventoryClientService inventoryClientService;
    private final PaymentClientService paymentClientService;
    private final NotificationClientService notificationClientService;

    /**
     * Fluxo principal: cria pedido → verifica estoque → processa pagamento → envia notificação.
     * Cada chamada externa passa pelo respectivo Circuit Breaker nos ClientService beans.
     */
    @Transactional
    public OrderResponse createOrder(OrderRequest request) {
        log.info("Iniciando criação de pedido para cliente={}", request.getCustomerId());

        // Passo 1: Cria o pedido com status PENDING
        Order order = Order.builder()
                .customerId(request.getCustomerId())
                .status(OrderStatus.PENDING)
                .totalAmount(BigDecimal.ZERO)
                .items(new ArrayList<>())
                .build();
        order = orderRepository.save(order);
        log.info("Pedido criado com id={} e status=PENDING", order.getId());

        // Passo 2: Verifica estoque para cada item (Circuit Breaker no InventoryClientService)
        BigDecimal totalAmount = BigDecimal.ZERO;
        List<OrderItem> items = new ArrayList<>();

        for (OrderItemRequest itemRequest : request.getItems()) {
            Boolean stockAvailable = inventoryClientService.checkStock(
                    itemRequest.getProductId(), itemRequest.getQuantity());

            if (!stockAvailable) {
                // Estoque insuficiente ou inventory-service offline (fallback retorna false)
                order.setStatus(OrderStatus.FAILED);
                orderRepository.save(order);
                log.warn("Pedido id={} FALHOU — estoque insuficiente para produtoId={}",
                        order.getId(), itemRequest.getProductId());
                throw new InsufficientStockException(
                        "Estoque insuficiente para o produto id=" + itemRequest.getProductId());
            }

            OrderItem item = OrderItem.builder()
                    .productId(itemRequest.getProductId())
                    .quantity(itemRequest.getQuantity())
                    .unitPrice(itemRequest.getUnitPrice())
                    .order(order)
                    .build();
            items.add(item);
            totalAmount = totalAmount.add(
                    itemRequest.getUnitPrice().multiply(BigDecimal.valueOf(itemRequest.getQuantity())));
        }

        order.setItems(items);
        order.setTotalAmount(totalAmount);
        order = orderRepository.save(order);

        // Passo 3: Processa pagamento (Circuit Breaker no PaymentClientService)
        PaymentRequest paymentRequest = PaymentRequest.builder()
                .orderId(order.getId())
                .customerId(request.getCustomerId())
                .amount(totalAmount)
                .build();

        PaymentResponse paymentResponse = paymentClientService.processPayment(paymentRequest);

        if (!"APPROVED".equals(paymentResponse.getStatus())) {
            order.setStatus(OrderStatus.FAILED);
            orderRepository.save(order);
            log.warn("Pedido id={} FALHOU — pagamento recusado: {}", order.getId(), paymentResponse.getMessage());
            throw new PaymentProcessingException(
                    "Pagamento não aprovado: " + paymentResponse.getMessage());
        }

        // Passo 4: Confirma o pedido
        order.setStatus(OrderStatus.CONFIRMED);
        order = orderRepository.save(order);
        log.info("Pedido id={} CONFIRMADO com sucesso", order.getId());

        // Passo 5: Envia notificação (Circuit Breaker no NotificationClientService — falha silenciosa)
        NotificationRequest notificationRequest = NotificationRequest.builder()
                .orderId(order.getId())
                .customerId(request.getCustomerId())
                .type("ORDER_CONFIRMED")
                .message(String.format("Seu pedido #%d foi confirmado! Total: R$ %.2f",
                        order.getId(), totalAmount))
                .build();
        notificationClientService.sendNotification(notificationRequest);

        return toResponse(order);
    }

    public OrderResponse getOrderById(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException("Pedido não encontrado com id=" + id));
        return toResponse(order);
    }

    public List<OrderResponse> getAllOrders() {
        return orderRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private OrderResponse toResponse(Order order) {
        List<OrderItemResponse> itemResponses = order.getItems().stream()
                .map(item -> OrderItemResponse.builder()
                        .id(item.getId())
                        .productId(item.getProductId())
                        .quantity(item.getQuantity())
                        .unitPrice(item.getUnitPrice())
                        .build())
                .collect(Collectors.toList());

        return OrderResponse.builder()
                .id(order.getId())
                .customerId(order.getCustomerId())
                .status(order.getStatus())
                .totalAmount(order.getTotalAmount())
                .createdAt(order.getCreatedAt())
                .items(itemResponses)
                .build();
    }
}

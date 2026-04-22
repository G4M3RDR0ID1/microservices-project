package com.microservices.inventory.service;

import com.microservices.inventory.dto.ProductRequest;
import com.microservices.inventory.dto.ProductResponse;
import com.microservices.inventory.dto.StockUpdateRequest;
import com.microservices.inventory.entity.Product;
import com.microservices.inventory.entity.Stock;
import com.microservices.inventory.repository.ProductRepository;
import com.microservices.inventory.repository.StockRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryService {

    private final ProductRepository productRepository;
    private final StockRepository stockRepository;

    /**
     * Verifica se há estoque disponível para a quantidade solicitada.
     * Retornado ao order-service via Feign.
     */
    public Boolean checkStock(Long productId, Integer requestedQuantity) {
        log.info("Verificando estoque — produtoId={}, qtdSolicitada={}", productId, requestedQuantity);

        Stock stock = stockRepository.findByProductId(productId)
                .orElse(null);

        if (stock == null) {
            log.warn("Produto id={} não encontrado no estoque", productId);
            return false;
        }

        boolean available = stock.getQuantity() >= requestedQuantity;
        log.info("Estoque — produtoId={}, qtdDisponível={}, disponível={}", productId, stock.getQuantity(), available);
        return available;
    }

    @Transactional
    public ProductResponse registerProduct(ProductRequest request) {
        log.info("Cadastrando produto: {}", request.getName());

        Product product = Product.builder()
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .build();
        product = productRepository.save(product);

        Stock stock = Stock.builder()
                .productId(product.getId())
                .quantity(request.getInitialStock() != null ? request.getInitialStock() : 0)
                .build();
        stock = stockRepository.save(stock);

        log.info("Produto cadastrado — id={}, estoque inicial={}", product.getId(), stock.getQuantity());
        return toResponse(product, stock);
    }

    @Transactional
    public ProductResponse updateStock(Long productId, StockUpdateRequest request) {
        log.info("Atualizando estoque — produtoId={}, novaQtd={}", productId, request.getQuantity());

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Produto não encontrado com id=" + productId));

        Stock stock = stockRepository.findByProductId(productId)
                .orElse(Stock.builder().productId(productId).build());

        stock.setQuantity(request.getQuantity());
        stock = stockRepository.save(stock);

        log.info("Estoque atualizado — produtoId={}, qtd={}", productId, stock.getQuantity());
        return toResponse(product, stock);
    }

    private ProductResponse toResponse(Product product, Stock stock) {
        return ProductResponse.builder()
                .id(product.getId())
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .stockQuantity(stock.getQuantity())
                .build();
    }
}

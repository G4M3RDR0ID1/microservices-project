# Microservices Project — Spring Boot 3 + Spring Cloud

Arquitetura de microsserviços com 4 serviços independentes e 1 API Gateway.

## Visão Geral

| Serviço              | Porta | Descrição                          |
|----------------------|-------|------------------------------------|
| api-gateway          | 8080  | Roteamento via Spring Cloud Gateway |
| order-service        | 8081  | Gerencia pedidos + orchestrador    |
| inventory-service    | 8082  | Gerencia estoque de produtos       |
| payment-service      | 8083  | Processa pagamentos                |
| notification-service | 8084  | Envia notificações                 |

## Fluxo Principal — POST /orders

```
Cliente → api-gateway (8080)
           → order-service (8081)
              → inventory-service (8082)  [Feign + Circuit Breaker]
              → payment-service (8083)    [Feign + Circuit Breaker]
              → notification-service (8084) [Feign + Circuit Breaker]
```

## Pré-requisitos

- Java 17+
- Maven 3.8+

## Como Compilar

```bash
# Na raiz do projeto (microservices-project/)
mvn clean package -DskipTests
```

## Como Subir os Serviços

> **Ordem recomendada** para subir os serviços:

**Terminal 1 — inventory-service:**
```bash
cd inventory-service
mvn spring-boot:run
```

**Terminal 2 — payment-service:**
```bash
cd payment-service
mvn spring-boot:run
```

**Terminal 3 — notification-service:**
```bash
cd notification-service
mvn spring-boot:run
```

**Terminal 4 — order-service:**
```bash
cd order-service
mvn spring-boot:run
```

**Terminal 5 — api-gateway:**
```bash
cd api-gateway
mvn spring-boot:run
```

> Cada serviço pode ser iniciado individualmente sem depender dos demais (o Circuit Breaker cuida das falhas).

---

## Testes via cURL

### 1. Verificar saúde dos serviços

```bash
curl http://localhost:8081/actuator/health
curl http://localhost:8082/actuator/health
curl http://localhost:8083/actuator/health
curl http://localhost:8084/actuator/health
```

### 2. Consultar produtos com estoque (carregados via data.sql)

Os produtos já estão pré-carregados no inventory-service:
- **Produto 1** (Notebook Dell): 100 unidades
- **Produto 2** (Mouse Logitech): 50 unidades
- **Produto 3** (Teclado HyperX): **0 unidades** (sem estoque)

### 3. Cadastrar um novo produto no inventory-service

```bash
curl -X POST http://localhost:8082/inventory/products \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Monitor LG 27\"",
    "description": "Monitor 4K IPS 27 polegadas",
    "price": 2800.00,
    "initialStock": 30
  }'
```

**Via API Gateway:**
```bash
curl -X POST http://localhost:8080/api/inventory/products \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Monitor LG 27\"",
    "description": "Monitor 4K IPS 27 polegadas",
    "price": 2800.00,
    "initialStock": 30
  }'
```

### 4. Fazer um pedido com sucesso (fluxo completo)

Usa produto 1 (100 unidades em estoque):

```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "cliente-123",
    "items": [
      {
        "productId": 1,
        "quantity": 2,
        "unitPrice": 3500.00
      }
    ]
  }'
```

**Resposta esperada:**
```json
{
  "id": 1,
  "customerId": "cliente-123",
  "status": "CONFIRMED",
  "totalAmount": 7000.00,
  "createdAt": "...",
  "items": [...]
}
```

### 5. Fazer um pedido com estoque insuficiente

Usa produto 3 (0 unidades em estoque) — ativa o fallback do Circuit Breaker:

```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "cliente-456",
    "items": [
      {
        "productId": 3,
        "quantity": 1,
        "unitPrice": 800.00
      }
    ]
  }'
```

**Resposta esperada (422):**
```json
{
  "error": "INSUFFICIENT_STOCK",
  "message": "Estoque insuficiente para o produto id=3",
  "timestamp": "..."
}
```

### 6. Testar Circuit Breaker manualmente

**Passo 1:** Derrube o inventory-service (Ctrl+C no Terminal 1).

**Passo 2:** Faça um pedido — o Circuit Breaker responderá imediatamente com o fallback:

```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "cliente-789",
    "items": [
      {
        "productId": 1,
        "quantity": 1,
        "unitPrice": 3500.00
      }
    ]
  }'
```

O inventoryFallback retorna `false` → pedido falha com INSUFFICIENT_STOCK sem esperar timeout.

Após 3 chamadas com falha (`minimumNumberOfCalls: 3`), o circuit breaker abre e para de chamar o serviço por `waitDurationInOpenState: 10s`.

### 7. Consultar estado do Circuit Breaker via Actuator

```bash
# Ver estado de todos os circuit breakers
curl http://localhost:8081/actuator/circuitbreakers | python -m json.tool

# Ver eventos recentes (chamadas, aberturas, fechamentos)
curl http://localhost:8081/actuator/circuitbreakerevents | python -m json.tool
```

**Estados possíveis:**
- `CLOSED` — funcionando normalmente
- `OPEN` — serviço com falhas, chamadas vão direto para o fallback
- `HALF_OPEN` — testando se o serviço voltou (permite `permittedNumberOfCallsInHalfOpenState: 2` chamadas)

### 8. Consultar pedido por ID

```bash
curl http://localhost:8080/api/orders/1
curl http://localhost:8080/api/orders
```

### 9. Consultar pagamento por pedido

```bash
curl http://localhost:8083/payments/1
```

### 10. Consultar notificações por pedido

```bash
curl http://localhost:8084/notifications/1
```

---

## H2 Console (banco em memória)

Cada serviço expõe o console H2 para inspeção:

| Serviço              | Console URL                        | JDBC URL                              |
|----------------------|------------------------------------|---------------------------------------|
| order-service        | http://localhost:8081/h2-console   | `jdbc:h2:mem:orderdb`                 |
| inventory-service    | http://localhost:8082/h2-console   | `jdbc:h2:mem:inventorydb`             |
| payment-service      | http://localhost:8083/h2-console   | `jdbc:h2:mem:paymentdb`               |
| notification-service | http://localhost:8084/h2-console   | `jdbc:h2:mem:notificationdb`          |

Usuário: `sa` | Senha: *(vazio)*

---

## Arquitetura do Circuit Breaker

```
order-service
├── InventoryClientService  @CircuitBreaker(name="inventory-service")
│   └── fallback: retorna false → pedido falha com InsufficientStockException
│
├── PaymentClientService    @CircuitBreaker(name="payment-service")
│   └── fallback: retorna PaymentResponse{status="FAILED"} → pedido falha
│
└── NotificationClientService @CircuitBreaker(name="notification-service")
    └── fallback: log de aviso + retorna resposta de falha silenciosa
                  (pedido já foi confirmado, notificação é não-crítica)
```

**Configuração de cada circuit breaker:**
```yaml
slidingWindowSize: 5          # avalia as últimas 5 chamadas
minimumNumberOfCalls: 3       # precisa de mínimo 3 chamadas para calcular a taxa
failureRateThreshold: 50      # abre se 50% ou mais das chamadas falharem
waitDurationInOpenState: 10s  # espera 10s antes de tentar HALF_OPEN
permittedNumberOfCallsInHalfOpenState: 2  # testa com 2 chamadas em HALF_OPEN
```

---

## Estrutura do Projeto

```
microservices-project/
├── pom.xml                          (POM pai — gerencia versões Spring Boot 3.2 + Cloud 2023.0)
├── api-gateway/                     (porta 8080)
│   └── src/main/resources/application.yml
├── order-service/                   (porta 8081)
│   └── src/main/java/com/microservices/order/
│       ├── client/                  (Feign Clients: Inventory, Payment, Notification)
│       ├── service/                 (OrderService + ClientServices com @CircuitBreaker)
│       ├── controller/              (OrderController)
│       ├── entity/                  (Order, OrderItem, OrderStatus)
│       ├── dto/                     (Request/Response DTOs)
│       └── exception/               (GlobalExceptionHandler + exceções customizadas)
├── inventory-service/               (porta 8082)
│   └── src/main/resources/data.sql  (3 produtos pré-carregados)
├── payment-service/                 (porta 8083)
└── notification-service/            (porta 8084)
```

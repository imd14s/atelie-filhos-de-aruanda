# Especificação: MercadoPago Gateway Adapter

## 1. Objetivo
Implementar a integração com o Mercado Pago como gateway de pagamento, permitindo processamento de pagamentos via cartão e PIX, gerenciamento de cartões salvos e consulta de transações.

## 2. Localização no Projeto
```
backend/src/main/java/com/atelie/ecommerce/
├── infrastructure/payment/
│   └── MercadoPagoGatewayAdapter.java
├── domain/payment/port/
│   └── PaymentGatewayPort.java
├── domain/payment/model/
│   ├── PaymentRequest.java
│   ├── PaymentResponse.java
│   ├── SavedCard.java
│   └── TransactionResult.java
└── application/service/payment/
    ├── PaymentService.java
    └── MercadoPagoCustomerClient.java
```

## 3. Tecnologias e Plugins
- **Framework:** Spring Boot 3.x
- **Biblioteca HTTP:** RestClient (Spring Web)
- **Serialização:** Jackson JSON
- **Integração:** Mercado Pago API v1

## 4. Dependências Relacionadas
- `PaymentGatewayPort` (Interface de Domínio)
- `MercadoPagoCustomerClient` (Cliente HTTP)
- `ServiceOrchestrator` (Orquestrador de serviços)
- `SavedCard` (Modelo de domínio)
- `TransactionResult` (Modelo de domínio)

## 5. Contrato de Interface (API)

### Métodos Principais

| Método | Descrição |
|--------|-----------|
| `getOrCreateCustomerId(UUID userId)` | Obtém ou cria ID do cliente no Mercado Pago |
| `saveCard(String customerId, String cardToken)` | Salva cartão tokenizado |
| `listCards(String customerId)` | Lista cartões do cliente |
| `deleteCard(String customerId, String cardId)` | Remove cartão |
| `processPayment(PaymentRequest request)` | Processa pagamento |
| `refund(String externalId, BigDecimal amount)` | Estorna pagamento |
| `searchByReference(String externalReference)` | Busca pagamento por referência |
| `getInstallments(BigDecimal amount, String bin, String paymentMethodId)` | Consulta parcelas |
| `searchTransactions(int page, int size)` | Lista transações |
| `findByExternalId(String paymentId, boolean isLiveMode)` | Busca transação por ID externo |

### Exemplo de PaymentRequest
```json
{
  "orderId": "uuid-a1b2c3d4",
  "amount": 149.90,
  "customerName": "João Silva",
  "customerEmail": "joao@email.com",
  "customerDocument": "12345678901",
  "customerPhone": "11999999999",
  "customerId": "customer-123",
  "paymentMethod": "card",
  "paymentMethodId": "visa",
  "token": "tok_abc123",
  "cardId": "card_xyz789",
  "installments": 3,
  "issuerId": " issuer_1",
  "deviceId": "device_abc123"
}
```

### Respostas Esperadas

#### TransactionResult (Sucesso)
```json
{
  "status": "approved",
  "statusDetail": "accredited",
  "externalId": "1234567890",
  "externalReference": "order-123",
  "paymentMethodId": "visa",
  "amount": 149.90,
  "qrCode": null,
  "qrCodeBase64": null,
  "ticketUrl": null,
  "error": false
}
```

#### TransactionResult (PIX)
```json
{
  "status": "pending",
  "statusDetail": "pending_waiting_payment",
  "externalId": "1234567891",
  "qrCode": "00020101021226990014br.gov.bcb.pix... ",
  "qrCodeBase64": "iVBORw0KGgoAAAANSUhEUgAA...",
  "ticketUrl": null,
  "error": false
}
```

#### SavedCard
```json
{
  "id": "card_abc123",
  "lastFourDigits": "1234",
  "issuerName": "Visa",
  "paymentMethodId": "visa",
  "thumbnail": "https://http2.mlstatic.com/...",
  "expirationMonth": 12,
  "expirationYear": 2028
}
```

### Códigos de Status
| Status | Descrição |
|--------|-----------|
| `approved` | Pagamento aprovado |
| `pending` | Pagamento pendente (PIX) |
| `in_process` | Pagamento em processamento |
| `rejected` | Pagamento rejeitado |
| `cancelled` | Pagamento cancelado |
| `refunded` | Pagamento estornado |

## 6. Testes e Garantia de Qualidade

### Testes Unitários
- **Cenário:** Processamento de cartão aprovado
  - Given: PaymentRequest válido com token
  - When: processPayment() é chamado
  - Then: Retorna TransactionResult com status "approved"

- **Cenário:** Processamento de PIX
  - Given: PaymentRequest com paymentMethod="pix"
  - When: processPayment() é chamado
  - Then: Retorna TransactionResult com qrCode

- **Cenário:** Cartão inválido
  - Given: PaymentRequest com token expirado
  - When: processPayment() é chamado
  - Then: Lança PaymentProcessingException

- **Cenário:** Estorno parcial
  - Given: Transação existente
  - When: refund() é chamado com amount menor que total
  - Then: Retorna status "refunded" com refund_id

### Testes de Integração
- `MercadoPagoGatewayAdapterDDTTest` - Validação de dependências Clean Architecture
- `PaymentServiceIntegrationTest` - Fluxos completos de pagamento

## 7. Credenciais e Variáveis de Ambiente
```env
# Mercado Pago
MP_ACCESS_TOKEN=test_token_123
MP_CLIENT_ID=client_id_123
MP_CLIENT_SECRET=client_secret_123
MP_API_URL=https://api.mercadopago.com
MP_WEBHOOK_URL=https://seudominio.com/api/webhooks/mercadopago
```

## 8. Modelo de Dados

### SavedCard (Domain Model)
| Campo | Tipo | Descrição |
|-------|------|-----------|
| id | String | ID do cartão no Mercado Pago |
| lastFourDigits | String | Últimos 4 dígitos |
| issuerName | String | Nome do emissor (Visa, Mastercard) |
| paymentMethodId | String | ID do método de pagamento |
| thumbnail | String | URL do thumbnail do cartão |
| expirationMonth | Integer | Mês de expiração |
| expirationYear | Integer | Ano de expiração |
| error | Boolean | Indica erro na operação |
| message | String | Mensagem de erro (se aplicável) |

### TransactionResult (Domain Model)
| Campo | Tipo | Descrição |
|-------|------|-----------|
| status | String | Status do pagamento |
| statusDetail | String | Detalhe do status |
| externalId | String | ID da transação no MP |
| externalReference | String | Referência externa (orderId) |
| paymentMethodId | String | Método de pagamento utilizado |
| amount | BigDecimal | Valor do pagamento |
| qrCode | String | QR Code PIX (Base64) |
| qrCodeBase64 | String | QR Code em Base64 |
| error | Boolean | Indica erro na operação |
| errorMessage | String | Mensagem de erro |

---

## Bloco para MASTER_INDEX.md

```markdown
### 💳 Payment Gateway (Mercado Pago)
- **Arquivo:** `spec/backend/payment-gateway.md`
- **Domínio:** Payment
- **Descrição:** Integração com Mercado Pago para processamento de pagamentos (cartão e PIX)
```
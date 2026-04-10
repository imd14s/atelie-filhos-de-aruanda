# Especificação: Checkout Controller

## 1. Objetivo
API REST para orquestração unificada do processo de checkout, combinando criação de pedido e processamento de pagamento em um único endpoint. Este é o ponto mais crítico do funil de conversão.

## 2. Localização no Projeto
```
backend/src/main/java/com/atelie/ecommerce/api/checkout/
├── CheckoutController.java
└── dto/
    ├── CheckoutProcessRequest.java
    ├── CheckoutResponse.java
    ├── CheckoutItemRequest.java
    └── CheckoutShippingRequest.java
```

## 3. Tecnologias e Plugins
- **Framework:** Spring Boot 3.x
- **Validação:** Jakarta Validation (@NotBlank, @Email, @Min, @Max, @Size)
- **Documentação:** OpenAPI/Swagger (@Tag, @Operation)
- **Segurança:** Spring Security com JWT
- **Pagamento:** Mercado Pago (interno via CheckoutService)

## 4. Dependências Relacionadas
- `CheckoutService` - Orquestrador de checkout
- `UserPrincipal` - Dados do usuário autenticado
- `CheckoutResult` - Resultado do processamento
- `PaymentResponse` - Resposta do gateway de pagamento

## 5. Contrato de Interface (API)

### Endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| POST | `/api/checkout` | Processar checkout unificado (pedido + pagamento) |

### POST /api/checkout

#### Parâmetros de Entrada

**Headers:**
| Nome | Tipo | Obrigatório | Descrição |
|------|------|--------------|-----------|
| Authorization | String | Sim | Bearer token JWT |
| Content-Type | String | Sim | application/json |

**Body (CheckoutProcessRequest):**
```json
{
  "customerName": "João Silva",
  "customerEmail": "joao@email.com",
  "paymentMethod": "pix",
  "paymentMethodId": "payment_method_id",
  "paymentToken": "token",
  "cardId": "card_id",
  "customerDocument": "12345678900",
  "customerDocumentType": "CPF",
  "installments": 1,
  "items": [
    {
      "productId": "uuid-produto",
      "variantId": "uuid-variante",
      "quantity": 2
    }
  ],
  "shipping": {
    "street": "Rua Example",
    "number": "123",
    "complement": "Apto 1",
    "neighborhood": "Bairro",
    "city": "São Paulo",
    "state": "SP",
    "zipCode": "01234567",
    "price": 15.90,
    "serviceId": "service_id"
  },
  "couponCode": "DESCONTO10",
  "discount": 10.00,
  "saveCard": false,
  "issuerId": "issuer_id",
  "deviceId": "device_id",
  "utm_source": "google",
  "utm_medium": "cpc",
  "utm_campaign": "campanha",
  "customerPhone": "+5511999999999",
  "securityCode": "123"
}
```

#### Campo a Campo (CheckoutProcessRequest)

| Campo | Tipo | Obrigatório | Validação | Descrição |
|-------|------|--------------|------------|------------|
| customerName | String | Sim | @NotBlank | Nome completo do cliente |
| customerEmail | String | Sim | @NotBlank, @Email | Email do cliente |
| paymentMethod | String | Não | Padrão: "pix" | Método de pagamento (pix, credit_card, etc) |
| paymentMethodId | String | Não | - | ID do método de pagamento no gateway |
| paymentToken | String | Não | - | Token do cartão para pagamento |
| cardId | String | Não | - | ID do cartão salvo |
| customerDocument | String | Não | - | CPF/CNPJ do cliente |
| customerDocumentType | String | Não | - | Tipo de documento (CPF, CNPJ) |
| installments | Integer | Não | 1-12 | Número de parcelas |
| items | List | Sim | @NotNull, @Size(min=1) | Itens do pedido |
| shipping | Object | Não | @Valid | Dados de entrega |
| couponCode | String | Não | - | Código do cupom |
| discount | BigDecimal | Não | Padrão: 0 | Valor do desconto |
| saveCard | Boolean | Não | Padrão: false | Salvar cartão para futuras compras |
| issuerId | String | Não | - | ID do emissor do cartão |
| customerPhone | String | Não | - | Telefone do cliente |
| securityCode | String | Não | - | Código de segurança (CVV) |

#### Respostas Esperadas

| Status | Descrição | Payload |
|--------|------------|----------|
| 201 Created | Checkout processado com sucesso | `CheckoutResponse` |
| 400 Bad Request | Dados inválidos | ErrorResponse |
| 401 Unauthorized | Token JWT inválido ou ausente | ErrorResponse |
| 422 Unprocessable Entity | Erro de validação de negócio | ErrorResponse |
| 500 Internal Server Error | Erro interno | ErrorResponse |

**Response (CheckoutResponse):**
```json
{
  "orderId": "uuid-pedido",
  "orderStatus": "PENDING",
  "payment": {
    "status": "pending",
    "provider": "mercadopago",
    "qrCode": "codigo-qr-pix",
    "qrCodeUrl": "url-qr-code",
    "externalId": "id-externo",
    "metadata": {
      "cardLastDigits": "1234"
    }
  }
}
```

## 6. Regras de Segurança

- **Autenticação:** Obrigatória (JWT Bearer token)
- **Roles:** CUSTOMER, ADMIN, EMPLOYEE
- **Validações:**
  - Token JWT deve ser válido e não expirado
  - Usuário deve ter role válida
  - Itens devem pertencer a produtos ativos

## 7. Fluxo de Execução

1. Recebe request com dados do cliente, itens, pagamento e shipping
2. Converte DTOs de API para objetos de domínio
3. Chama `CheckoutService.processCheckout()`
4. CheckoutService orquestra:
   - Criação do pedido (validação de estoque, preços)
   - Aplicação de cupons
   - Processamento de pagamento via gateway
5. Converte resposta do domínio para DTO de API
6. Retorna 201 com CheckoutResponse ou erro apropriado

## 8. Testes e Garantia de Qualidade

### Cenários de Sucesso
- [CF] Checkout PIX completo com dados válidos
- [CF] Checkout cartão com parcelamento
- [CF] Checkout com cupom de desconto válido
- [CF] Checkout com cartão salvo

### Cenários de Falha
- [FE] Estoque insuficiente
- [FE] Cupom expirado ou inválido
- [FE] Pagamento recusado pelo gateway
- [FE] Dados de shipping inválidos
- [SI] Tentativa de injeção de preço negativo
- [SA] Usuário não autenticado tenta checkout

## 9. Variáveis de Ambiente

| Variável | Descrição |
|----------|-----------|
| MERCADO_PAGO_ACCESS_TOKEN | Token de acesso Mercado Pago |
| MERCADO_PAGO_PUBLIC_KEY | Chave pública Mercado Pago |
| JWT_SECRET | Secret para assinatura JWT |

---

*Última atualização: 06/04/2026*
*Documento gerado conforme skill docs.md*
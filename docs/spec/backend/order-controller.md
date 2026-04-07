# Especificação: Order Controller

## 1. Objetivo
API REST para gestão completa do ciclo de vida dos pedidos dos clientes, incluindo criação, consulta, atualização de status e logística reversa.

## 2. Localização no Projeto
```
backend/src/main/java/com/atelie/ecommerce/api/order/
├── OrderController.java
├── dto/
│   ├── CreateOrderRequest.java
│   ├── OrderResponse.java
│   ├── OrderStatusUpdateRequest.java
│   └── OrderReverseLabelResponse.java
└── mapper/
    └── OrderMapper.java
```

## 3. Tecnologias e Plugins
- **Framework:** Spring Boot 3.x
- **Validação:** Jakarta Validation
- **Documentação:** OpenAPI/Swagger
- **Segurança:** Spring Security com JWT + Authorization customizada
- **Paginação:** Spring Data

## 4. Dependências Relacionadas
- `OrderService` - Gestão de pedidos
- `ReverseLogisticsService` - Logística reversa
- `OrderMapper` - Conversão domínio <-> DTO
- `OrderAuthorizer` - Autorização customizada

## 5. Contrato de Interface (API)

### Endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| POST | `/api/orders` | Criar novo pedido |
| GET | `/api/orders` | Listar todos os pedidos (Admin) |
| GET | `/api/orders/me` | Listar pedidos do usuário logado |
| GET | `/api/orders/{id}` | Consultar pedido específico |
| PATCH | `/api/orders/{id}/status` | Atualizar status do pedido |
| POST | `/api/orders/{id}/reverse-logistics` | Gerar etiqueta de logística reversa |

### Autenticação e Autorização

| Endpoint | Autenticação | Roles/Permissões |
|----------|--------------|------------------|
| POST /orders | Obrigatória | CUSTOMER, ADMIN, EMPLOYEE |
| GET /orders | Obrigatória | ADMIN apenas |
| GET /orders/me | Obrigatória | CUSTOMER, ADMIN, EMPLOYEE |
| GET /orders/{id} | Obrigatória | Proprietário ou ADMIN |
| PATCH /orders/{id}/status | Obrigatória | Proprietário (cancelamento) ou ADMIN (status críticos) |
| POST /orders/{id}/reverse-logistics | Obrigatória | ADMIN apenas |

### POST /api/orders

#### Request (CreateOrderRequest)
```json
{
  "source": "storefront",
  "externalId": "external-id",
  "customerName": "João Silva",
  "customerEmail": "joao@email.com",
  "items": [
    {
      "productId": "uuid-produto",
      "variantId": "uuid-variante",
      "quantity": 2
    }
  ],
  "shippingStreet": "Rua Example",
  "shippingNumber": "123",
  "shippingComplement": "Apto 1",
  "shippingNeighborhood": "Bairro",
  "shippingCity": "São Paulo",
  "shippingState": "SP",
  "shippingZipCode": "01234567",
  "shippingCost": 15.90,
  "shippingServiceId": "service-id",
  "shippingProvider": "melhor_envio",
  "paymentMethod": "pix",
  "discount": 10.00,
  "couponCode": "DESCONTO10",
  "utmSource": "google",
  "utmMedium": "cpc",
  "customerDocument": "12345678900",
  "customerPhone": "+5511999999999",
  "installments": 1
}
```

#### Responses
| Status | Descrição |
|--------|------------|
| 201 Created | Pedido criado com sucesso |
| 400 Bad Request | Dados inválidos |
| 401 Unauthorized | Token inválido |
| 422 Unprocessable Entity | Erro de validação (estoque, etc) |

### GET /api/orders/{id}

#### Response (OrderResponse)
```json
{
  "id": "uuid-pedido",
  "source": "storefront",
  "status": "PAID",
  "customerName": "João Silva",
  "customerEmail": "joao@email.com",
  "items": [...],
  "shipping": {...},
  "payment": {...},
  "totalAmount": 150.00,
  "createdAt": "2026-04-06T10:00:00Z",
  "updatedAt": "2026-04-06T10:05:00Z"
}
```

### PATCH /api/orders/{id}/status

#### Request (OrderStatusUpdateRequest)
```json
{
  "status": "CANCELED",
  "reason": "Cliente solicitou cancelamento"
}
```

#### Status Disponíveis
- PENDING (inicial)
- PAID (aprovado)
- SHIPPED (enviado)
- OUT_FOR_DELIVERY (em entrega)
- DELIVERED (entregue)
- CANCELED (cancelado)

#### Rules de Autorização
- **Proprietário:** Pode cancelar apenas se status for PENDING
- **Admin:** Pode alterar qualquer status, exceto reverter para PENDING

### POST /api/orders/{id}/reverse-logistics

#### Response (OrderReverseLabelResponse)
```json
{
  "labelUrl": "https://etiqueta.link/123",
  "trackingCode": "ABC123456",
  "serviceId": 1
}
```

## 6. Regras de Negócio

1. **Criação:** Validar estoque antes de criar pedido
2. **Consulta:** Usuário só vê seus próprios pedidos (exceto ADMIN)
3. **Cancelamento:** Apenas pedidos PENDING podem ser cancelados pelo cliente
4. **Status Críticos:** Alteração para PAID, SHIPPED, OUT_FOR_DELIVERY requer role ADMIN
5. **Logística Reversa:** Apenas ADMIN pode gerar etiqueta de retorno

## 7. Testes e Garantia de Qualidade

### Cenários de Sucesso
- [CF] Criar pedido com dados válidos
- [CF] Listar pedidos do usuário logado
- [CF] Admin lista todos os pedidos
- [CF] Cancelar pedido PENDING como cliente
- [CF] Atualizar status como ADMIN

### Cenários de Falha
- [FE] Estoque insuficiente
- [FE] Tentativa de cancelar pedido já pago
- [SA] Usuário tenta acessar pedido de outro
- [SA] Cliente tenta alterar status crítico

## 8. Variáveis de Ambiente

| Variável | Descrição |
|----------|-----------|
| MELHOR_ENVIO_API_KEY | API Key Melhor Envio |
| JWT_SECRET | Secret para assinatura JWT |

---

*Última atualização: 06/04/2026*
*Documento gerado conforme skill docs.md*
# Especificação: UserSubscriptionController

## 1. Objetivo
API REST para gestão de assinaturas do usuário autenticado. Permite listar assinaturas ativas, criar novas e atualizar status.

## 2. Localização no Projeto
```
backend/src/main/java/com/atelie/ecommerce/api/subscription/
├── UserSubscriptionController.java
├── SubscriptionCouponController.java
├── dto/
│   ├── SubscriptionRequestDTO.java
│   ├── UserSubscriptionResponse.java
│   └── UserSubscriptionItemResponse.java
└── mapper/
    └── UserSubscriptionMapper.java
```

## 3. Tecnologias e Plugins
- **Framework:** Spring Boot 3.x
- **Segurança:** Spring Security com @PreAuthorize
- **Validação:** Jakarta Validation (@Valid, @NotNull, @NotBlank)
- **MapStruct:** Conversão domínio <-> DTO

## 4. Dependências Relacionadas
- `UserSubscriptionService` - Lógica de gestão de assinaturas
- `SubscriptionPlanService` - Planos disponíveis
- `SubscriptionCouponService` - Gestão de cupons
- `PaymentService` - Validação de cartão
- `J3FlexCepService` - Validação de CEP

## 5. Contrato de Interface (API)

### Endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| GET | `/api/subscriptions/my` | Listar assinaturas do usuário |
| POST | `/api/subscriptions` | Criar nova assinatura |
| PATCH | `/api/subscriptions/{id}/status` | Atualizar status da assinatura |
| GET | `/api/subscriptions/{id}/coupons` | Listar cupons da assinatura |
| POST | `/api/subscriptions/{id}/coupons/validate` | Validar cupom |
| POST | `/api/subscriptions/{id}/coupons/{code}/use` | Usar cupom |

### Autenticação
Todos os endpoints exigem autenticação JWT via `@PreAuthorize("isAuthenticated()")`

### GET /api/subscriptions/my

#### Response (List<UserSubscriptionResponse>)
```json
[
  {
    "id": "uuid-assinatura",
    "planId": "uuid-plano",
    "planName": "Caixa Mensal Feminina",
    "userId": "uuid-usuario",
    "status": "ACTIVE",
    "frequency": "MONTHLY",
    "currentBoxId": "uuid-caixa",
    "items": [
      {
        "productId": "uuid-produto",
        "productName": "Vestido Floral",
        "quantity": 1,
        "price": 189.90
      }
    ],
    "nextBillingDate": "2026-05-01",
    "totalValue": 199.90,
    "createdAt": "2026-01-01T00:00:00"
  }
]
```

### POST /api/subscriptions

#### Request (SubscriptionRequestDTO)
```json
{
  "planId": "uuid-plano",
  "frequency": "MONTHLY",
  "cardToken": "token-cartao-mercado-pago",
  "shippingAddressId": "uuid-endereco",
  "useDynamicAddress": true,
  "items": [
    {
      "productId": "uuid-produto-1",
      "quantity": 1
    }
  ]
}
```

**Validações:**
- `planId`: Obrigatório (@NotNull)
- `frequency`: Obrigatório (@NotBlank) - WEEKLY, BIWEEKLY, MONTHLY
- `cardToken`: Obrigatório (@NotBlank) - Token do Mercado Pago
- `items`: Lista de produtos (opicional)

#### Response (UserSubscriptionResponse)
```json
{
  "id": "uuid-assinatura",
  "planId": "uuid-plano",
  "planName": "Caixa Mensal Feminina",
  "userId": "uuid-usuario",
  "status": "ACTIVE",
  "frequency": "MONTHLY",
  "items": [...],
  "nextBillingDate": "2026-05-01",
  "totalValue": 199.90,
  "createdAt": "2026-04-06T00:00:00"
}
```

### PATCH /api/subscriptions/{id}/status

#### Query Parameters
| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| status | String | Novo status (CANCEL, PAUSE, ACTIVE) |

#### Response (UserSubscriptionResponse)
```json
{
  "id": "uuid-assinatura",
  "status": "PAUSED",
  ...
}
```

### GET /api/subscriptions/{id}/coupons

#### Response (List<SubscriptionCouponResponse>)
```json
[
  {
    "code": "AFDA-ABC12345",
    "discountPercentage": 10.00,
    "discountFixed": null,
    "expiresAt": "2026-05-06T00:00:00",
    "usageCount": 0,
    "maxUsageCount": 1,
    "active": true,
    "usedAt": null
  }
]
```

### POST /api/subscriptions/{id}/coupons/validate

#### Request
```json
{
  "code": "AFDA-ABC12345"
}
```

#### Response
```json
{
  "valid": true,
  "message": "Cupom válido",
  "discountPercentage": 10.00,
  "discountFixed": null
}
```

### POST /api/subscriptions/{id}/coupons/{code}/use

#### Response
```json
{
  "success": true,
  "message": "Cupom utilizado com sucesso"
}
```

## 6. Regras de Negócio

| Regra | Descrição |
|-------|-----------|
| **Status** | PENDING_PAYMENT, ACTIVE, PAUSED, CANCELLED, EXPIRED |
| **Frequência** | WEEKLY (7 dias - 5% desc), BIWEEKLY (15 dias - 10% desc), MONTHLY (30 dias - 15% desc) |
| **Card Token** | Obrigatório - Token do Mercado Pago para cobranças recorrentes |
| **Endereço** | Suporta endereço fixo ou dinâmico (vinculado ao perfil) |
| **Items** | Produtos selecionados da lista do plano (opicional) |
| **Cupons** | Gerados automaticamente para planos do tipo COUPON_PACK |
| **Validação CEP** | Usa J3Flex para validar área de entrega |

## 7. Validações de Segurança

### IDOR Protection
Todos os endpoints de cupons verificam se a assinatura pertence ao usuário autenticado:
- `getCoupons()` - Verifica propriedade
- `validateCoupon()` - Verifica propriedade  
- `useCoupon()` - Verifica propriedade

### Validação de Cartão
- CardToken obrigatório na criação
- Integração com PaymentService para validar customer
- Salva cartão no Mercado Pago antes de criar assinatura

---

*Última atualização: 07/04/2026*
*Documento atualizado conforme implementation*

# Especificação: UserSubscriptionController

## 1. Objetivo
API REST para gestão de assinaturas do usuário autenticado. Permite listar assinaturas ativas, criar novas e atualizar status.

## 2. Localização no Projeto
```
backend/src/main/java/com/atelie/ecommerce/api/subscription/
├── UserSubscriptionController.java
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
- **MapStruct:** Conversão domínio <-> DTO

## 4. Dependências Relacionadas
- `UserSubscriptionService` - Lógica de gestão de assinaturas
- `SubscriptionPlanService` - Planos disponíveis

## 5. Contrato de Interface (API)

### Endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| GET | `/api/subscriptions/my` | Listar assinaturas do usuário |
| POST | `/api/subscriptions` | Criar nova assinatura |
| PATCH | `/api/subscriptions/{id}/status` | Atualizar status da assinatura |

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
  "items": [
    {
      "productId": "uuid-produto-1",
      "quantity": 1
    }
  ]
}
```

#### Response (UserSubscriptionResponse)
```json
{
  "id": "uuid-assinatura",
  "planId": "uuid-plano",
  "planName": "Caixa Mensal Feminina",
  "userId": "uuid-usuario",
  "status": "PENDING_PAYMENT",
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

## 6. Regras de Negócio

| Regra | Descrição |
|-------|-----------|
| **Status** | PENDING_PAYMENT, ACTIVE, PAUSED, CANCELLED, EXPIRED |
| **Frequência** | WEEKLY, MONTHLY, BIMONTHLY, QUARTERLY |
| **Card Token** | Token do Mercado Pago para cobranças recorrentes |
| **Endereço** | Endereço de entrega para cada caixa |
| **Items** | Produtos selecionados da lista do plano |

---

*Última atualização: 06/04/2026*
*Documento gerado conforme skill docs.md*

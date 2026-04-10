# Especificação: SubscriptionPlanController

## 1. Objetivo
API REST para gestão de planos de assinatura (subscription boxes). Permite criar, listar, atualizar e remover planos de assinatura.

## 2. Localização no Projeto
```
backend/src/main/java/com/atelie/ecommerce/api/subscription/
├── SubscriptionPlanController.java
├── dto/
│   ├── SubscriptionPlanRequest.java
│   ├── SubscriptionPlanResponse.java
│   ├── SubscriptionFrequencyRuleResponse.java
│   └── SubscriptionPlanProductResponse.java
└── mapper/
    └── SubscriptionPlanMapper.java
```

## 3. Tecnologias e Plugins
- **Framework:** Spring Boot 3.x
- **Upload:** MultipartFile para imagens
- **MapStruct:** Conversão domínio <-> DTO

## 4. Dependências Relacionadas
- `SubscriptionPlanService` - Lógica de gestão de planos

## 5. Contrato de Interface (API)

### Endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| GET | `/api/subscription-plans` | Listar todos os planos |
| GET | `/api/subscription-plans/active` | Listar planos ativos |
| GET | `/api/subscription-plans/{id}` | Buscar plano por ID |
| POST | `/api/subscription-plans` | Criar novo plano |
| PUT | `/api/subscription-plans/{id}` | Atualizar plano |
| DELETE | `/api/subscription-plans/{id}` | Remover plano |

### Autenticação
Todos os endpoints são públicos (sem @PreAuthorize)

### GET /api/subscription-plans

#### Response (List<SubscriptionPlanResponse>)
```json
[
  {
    "id": "uuid-plano",
    "name": "Caixa Mensal Feminina",
    "type": "MONTHLY_BOX",
    "description": "Caixa mensal com peças selecionadas",
    "detailedDescription": "Descrição completa...",
    "imageUrl": "https://imagem.jpg",
    "basePrice": 199.90,
    "minProducts": 3,
    "maxProducts": 5,
    "isCouponPack": false,
    "couponBundleCount": null,
    "couponDiscountPercentage": null,
    "couponValidityDays": null,
    "active": true,
    "frequencyRules": [...],
    "products": [...],
    "createdAt": "2026-01-01T00:00:00"
  }
]
```

### GET /api/subscription-plans/active

Retorna apenas planos com `active=true`

### POST /api/subscription-plans

#### Request (SubscriptionPlanRequest)
```json
{
  "name": "Caixa Mensal Feminina",
  "type": "MONTHLY_BOX",
  "description": "Caixa mensal com peças selecionadas",
  "detailedDescription": "Descrição completa...",
  "basePrice": 199.90,
  "minProducts": 3,
  "maxProducts": 5,
  "isCouponPack": false,
  "active": true,
  "frequencyRules": [
    {
      "frequency": "MONTHLY",
      "discountPercentage": 10
    }
  ],
  "products": [
    {
      "productId": "uuid-produto",
      "quantity": 1
    }
  ]
}
```

### PUT /api/subscription-plans/{id}

Mesma estrutura do POST, com atualização parcial

### DELETE /api/subscription-plans/{id}

#### Response
- **204 No Content:** Plano removido
- **404 Not Found:** Plano não encontrado

## 6. Regras de Negócio

| Regra | Descrição |
|-------|-----------|
| **Tipos** | MONTHLY_BOX (caixa mensal), COUPON_PACK (pacote cupons) |
| **Preço base** | Obrigatório, deve ser maior que 0 |
| **Produtos** | Lista de produtos incluídos na caixa |
| **Regras de frequência** | Descontos por frequência de entrega |
| **Imagem** | Opcional, upload via MultipartFile |

---

*Última atualização: 06/04/2026*
*Documento gerado conforme skill docs.md*

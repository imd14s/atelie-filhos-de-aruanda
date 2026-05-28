# Especificação: CouponController

## 1. Objetivo
API REST para consulta e validação de cupons de desconto pelo usuário autenticado. Permite listar cupons do usuário e validar cupons durante o checkout.

## 2. Localização no Projeto
```
backend/src/main/java/com/atelie/ecommerce/api/marketing/
├── CouponController.java
├── dto/
│   ├── CouponResponseDTO.java
│   ├── CouponValidationRequest.java
│   └── CouponValidationResponse.java
└── mapper/
    └── CouponMapper.java
```

## 3. Tecnologias e Plugins
- **Framework:** Spring Boot 3.x
- **Segurança:** Spring Security com @PreAuthorize
- **MapStruct:** Conversão domínio <-> DTO

## 4. Dependências Relacionadas
- `CouponService` - Lógica de validação e listagem de cupons
- `CouponMapper` - Mapeamento de objetos
- `CouponUserUsageGateway` - Controle de uso por usuário
- `SubscriptionValidationService` - Verificação de assinatura ativa

## 5. Contrato de Interface (API)

### Endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| GET | `/api/catalog/coupons/me` | Listar cupons do usuário autenticado |
| POST | `/api/catalog/coupons/validations` | Validar cupom no checkout |

### Autenticação
Todos os endpoints exigem autenticação JWT via `@PreAuthorize("isAuthenticated()")`

### GET /api/catalog/coupons/me

#### Response (Page<CouponResponseDTO>)
```json
{
  "content": [
    {
      "id": "uuid-coupon",
      "code": "DESCONTO10",
      "discountType": "PERCENTAGE",
      "discountValue": 10.00,
      "minPurchaseAmount": 100.00,
      "validFrom": "2026-01-01T00:00:00",
      "expiresAt": "2026-12-31T23:59:59",
      "active": true,
      "usageLimit": 100,
      "usageCount": 25,
      "usageLimitPerUser": 3,
      "isPublic": true,
      "requiresSubscription": false
    }
  ],
  "totalElements": 1,
  "totalPages": 1,
  "size": 20,
  "number": 0
}
```

### POST /api/catalog/coupons/validations

#### Request (CouponValidationRequest)
```json
{
  "code": "DESCONTO10",
  "total": 200.00,
  "items": [
    {
      "variantId": "uuid-variant-1",
      "price": 100.00,
      "quantity": 2
    }
  ]
}
```

#### Response (CouponValidationResponse)
```json
{
  "valid": true,
  "code": "DESCONTO10",
  "discountType": "PERCENTAGE",
  "discountAmount": 20.00,
  "finalTotal": 180.00,
  "message": "Cupom aplicado com sucesso"
}
```

#### Responses
| Status | Descrição |
|--------|------------|
| 200 OK | Cupom válido e aplicado |
| 400 Bad Request | Cupom inválido ou expirado |
| 401 Unauthorized | Token inválido |

## 6. Regras de Negócio

| Regra | Descrição |
|-------|-----------|
| **Validação** | Cupom deve estar ativo, dentro do período de validade e não ter atingido o limite de uso |
| **Valor mínimo** | Verifica se o total da compra atinge o valor mínimo configurado no cupom |
| **Tipos de desconto** | PERCENTAGE (porcentagem) ou FIXED (valor fixo) |
| **Aplicação** | O desconto é calculado sobre o total dos itens elegíveis |
| **Público/Exclusivo** | Se `isPublic=true`, todos clientes logados podem usar. Se `false`, apenas o owner (criador do cupom) |
| **Assinatura** | Se `requiresSubscription=true`, apenas usuários com assinatura ACTIVE podem usar |
| **Limite por usuário** | Cada usuário pode usar o cupom no máximo `usageLimitPerUser` vezes |
| **Produtos específicos** | Se `validProductIds` estiver preenchido, o cupom é válido apenas para esses produtos |

## 7. Campos dos DTOs

### CouponRequestDTO (Criação/Edição)
| Campo | Tipo | Obrigatório | Descrição |
|-------|------|-------------|------------|
| code | String | Sim | Código único do cupom |
| type | CouponType | Sim | PERCENTAGE ou FIXED |
| value | BigDecimal | Sim | Valor do desconto |
| minPurchaseValue | BigDecimal | Não | Valor mínimo de compra |
| maxUsage | Integer | Não | Limite total de uso (usageLimit) |
| usageLimitPerUser | Integer | Não | Limite de uso por usuário |
| expiresAt | LocalDateTime | Não | Data de expiração |
| active | boolean | Não | Status ativo (default: true) |
| isPublic | Boolean | Não | Se true = público, false = exclusivo (default: true) |
| requiresSubscription | Boolean | Não | Se true = requer assinatura ativa |
| validProductIds | List<UUID> | Não | Lista de produtos válidos |

### CouponResponseDTO (Resposta)
| Campo | Tipo | Descrição |
|-------|------|------------|
| id | UUID | Identificador do cupom |
| code | String | Código do cupom |
| description | String | Descrição (opcional) |
| discountType | String | PERCENTAGE ou FIXED |
| discountValue | BigDecimal | Valor do desconto |
| minPurchaseAmount | BigDecimal | Valor mínimo de compra |
| validFrom | LocalDateTime | Data de início de validade |
| expiresAt | LocalDateTime | Data de expiração |
| active | boolean | Status ativo |
| usageLimit | Integer | Limite total de uso |
| usageCount | Integer | Quantidade de vezes usado |
| usageLimitPerUser | Integer | Limite por usuário |
| isPublic | Boolean | Público ou exclusivo |
| requiresSubscription | Boolean | Requer assinatura |

## 8. Testes e Garantia de Qualidade

### Cenários de Sucesso
- [CF] Listar cupons ativos do usuário
- [CF] Validar cupom de percentage válido
- [CF] Validar cupom de valor fixo válido
- [CF] Aplicar cupom com valor mínimo atingido
- [CF] Aplicar cupom público (isPublic=true) para qualquer usuário
- [CF] Aplicar cupom para usuário com assinatura ativa
- [CF] Aplicar cupom com limite por usuário não atingido

### Cenários de Falha
- [FE] Cupom expirado
- [FE] Cupom inativo
- [FE] Limite de uso atingido
- [FE] Valor mínimo não atingido
- [FE] Cupom não encontrado
- [FE] Cupom exclusivo (isPublic=false) usado por não-dono
- [FE] Cupom requer assinatura mas usuário não tem
- [FE] Limite por usuário atingido
- [FE] Produto não está na lista de produtos válidos

---

*Última atualização: 06/04/2026*
*Documento gerado conforme skill docs.md*
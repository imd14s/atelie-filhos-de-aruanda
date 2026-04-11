# 📋 Creator Program - API Layer Documentation

## Visão Geral

Esta documentação descreve as APIs REST implementadas para o **Creator Program** no backend da aplicação.

---

## 📁 Estrutura de Pacotes

```
backend/src/main/java/com/atelie/ecommerce/
├── api/creator/
│   ├── AdminCreatorController.java      # APIs administrativas
│   ├── CreatorController.java            # APIs para creators
│   └── CreatorPublicController.java      # APIs públicas
├── application/dto/creator/
│   ├── CreatorDTO.java
│   ├── CreatorRequest.java
│   ├── CreatorApprovalRequest.java
│   ├── CreatorCommissionDTO.java
│   ├── CreatorMetricsDTO.java
│   ├── CreatorSupportMessageDTO.java
│   ├── CreatorCouponDTO.java
│   ├── CreatorListResponseDTO.java
│   ├── CreatorSupportMessageRequest.java
│   ├── CreatorCommissionConfigRequest.java
│   └── CreatorCouponConfigRequest.java
└── api/creator/mapper/
    ├── CreatorMapper.java
    └── CreatorCommissionMapper.java
```

---

## 🔐 Endpoints Implementados

### 1. Admin Creator Controller (`/api/admin/creators`)
**RBAC:** `ADMIN`

| Método | Endpoint | Descrição | Request | Response |
|--------|----------|-----------|---------|----------|
| `GET` | `/api/admin/creators` | Listar creators com filtros | - | `CreatorListResponseDTO` |
| `GET` | `/api/admin/creators/{id}` | Detalhes do creator | - | `CreatorDTO` |
| `POST` | `/api/admin/creators` | Criar creator | `CreatorRequest` | `CreatorDTO` |
| `PATCH` | `/api/admin/creators/{id}/approve` | Aprovar creator | `CreatorApprovalRequest` | `CreatorDTO` |
| `PATCH` | `/api/admin/creators/{id}/reject` | Rejeitar creator | - | `void` |
| `PATCH` | `/api/admin/creators/{id}/suspend` | Suspender creator | - | `void` |
| `PATCH` | `/api/admin/creators/{id}/reinstate` | Reativar creator | - | `void` |
| `PUT` | `/api/admin/creators/{id}/commission` | Alterar comissão | `CreatorCommissionConfigRequest` | `void` |
| `PUT` | `/api/admin/creators/{id}/coupon` | Configurar cupom | `CreatorCouponConfigRequest` | `void` |
| `GET` | `/api/admin/creators/{id}/commissions` | Extrato de comissões | - | `List<CreatorCommissionDTO>` |
| `GET` | `/api/admin/creators/{id}/metrics` | Métricas do creator | - | `CreatorMetricsDTO` |

### 2. Creator Controller (`/api/creator`)
**RBAC:** `CREATOR`

| Método | Endpoint | Descrição | Request | Response |
|--------|----------|-----------|---------|----------|
| `GET` | `/api/creator/dashboard` | Métricas do dashboard | - | `CreatorMetricsDTO` |
| `GET` | `/api/creator/coupon` | Meus cupons | - | `CreatorCouponDTO` |
| `GET` | `/api/creator/commissions` | Minhas comissões | - | `List<CreatorCommissionDTO>` |
| `GET` | `/api/creator/metrics` | Minhas métricas | - | `CreatorMetricsDTO` |
| `POST` | `/api/creator/support/message` | Enviar mensagem | `CreatorSupportMessageRequest` | `CreatorSupportMessageDTO` |
| `GET` | `/api/creator/support/messages` | Histórico de mensagens | - | `List<CreatorSupportMessageDTO>` |

### 3. Creator Public Controller (`/api/creator`)
**RBAC:** `PUBLIC`

| Método | Endpoint | Descrição | Request | Response |
|--------|----------|-----------|---------|----------|
| `POST` | `/api/creator/apply` | Solicitar virar creator | `CreatorRequest` | `CreatorDTO` |
| `GET` | `/api/creator/{code}/validate` | Validar cupom | - | `void` |

---

## 📦 DTOs (Data Transfer Objects)

### CreatorDTO
```java
public record CreatorDTO(
    UUID id,
    UUID userId,
    String name,
    String email,
    String code,
    BigDecimal commissionRate,
    String status,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    LocalDateTime approvedAt,
    LocalDateTime suspendedAt
)
```

### CreatorRequest
```java
public record CreatorRequest(
    UUID userId,
    String name,
    String email
)
```

### CreatorApprovalRequest
```java
public record CreatorApprovalRequest(
    UUID creatorId,
    BigDecimal commissionRate,
    BigDecimal couponDiscountPercentage,
    String couponCode
)
```

### CreatorMetricsDTO
```java
public record CreatorMetricsDTO(
    BigDecimal totalSales,
    BigDecimal totalCommissions,
    BigDecimal pendingCommissions,
    BigDecimal availableCommissions,
    BigDecimal paidCommissions,
    Integer totalOrders,
    Integer totalCouponsUsed,
    BigDecimal conversionRate
)
```

---

## 🧪 Testes DDT Implementados

### AdminCreatorControllerIntegrationTest
- ✅ `getAll_ShouldReturnEmptyList_WhenNoCreators`
- ✅ `getById_ShouldReturn404_WhenNotFound`
- ✅ `create_ShouldCreateCreator_WhenValidRequest`
- ✅ `create_ShouldReturn400_WhenInvalidRequest`
- ✅ `approveCreator_ShouldApprove_WhenValid`
- ✅ `rejectCreator_ShouldReject_WhenValid`
- ✅ `suspendCreator_ShouldSuspend_WhenValid`
- ✅ `reinstateCreator_ShouldReinstate_WhenValid`
- ✅ `updateCommission_ShouldUpdate_WhenValid`
- ✅ `updateCoupon_ShouldUpdate_WhenValid`
- ✅ `getCommissions_ShouldReturnList`
- ✅ `getMetrics_ShouldReturnMetrics`
- ✅ `getAll_ShouldReturn403_WhenNotAdmin`

### AdminCreatorControllerSecurityTest
- ✅ `getAll_ShouldReturn401_WhenAnonymous`
- ✅ `getById_ShouldReturn403_WhenNotAdmin`
- ✅ `create_ShouldPreventSqlInjection`
- ✅ `getById_ShouldPreventEnumeration`
- ✅ `updateCommission_ShouldValidateBounds`
- ✅ `updateCoupon_ShouldValidateDiscount`

---

## 🔒 Regras de Segurança Implementadas

1. **RBAC (Role-Based Access Control)**
   - `ADMIN`: Acesso total às APIs administrativas
   - `CREATOR`: Acesso às APIs do creator
   - `PUBLIC`: APIs de solicitação e validação

2. **Validações de Input**
   - Validação de UUID
   - Validação de taxas (0-50% para comissão, max 5% para cupom)
   - Prevenção contra SQL injection
   - Sanitização de inputs

3. **Proteções Adicionais**
   - CSRF protection
   - Validação de limites (bounds checking)
   - Prevenção contra enumeração de IDs

---

## 🔄 Fluxo de Status do Creator

```
PENDING → APPROVED (Admin aprova)
        → REJECTED (Admin rejeita)

APPROVED → SUSPENDED (Admin suspende)

SUSPENDED → APPROVED (Admin reativa)
```

---

## 📝 Próximos Passos

1. **Implementar Services** (Agente 2)
   - `CreatorService`
   - `CreatorCommissionService`
   - `CreatorMetricsService`

2. **Implementar Domain Models** (Agente 1)
   - `Creator` entity
   - `CreatorCommission` entity
   - `CreatorCoupon` entity
   - `CreatorSupportMessage` entity

3. **Implementar Repositories** (Agente 2)
   - `CreatorRepository`
   - `CreatorCommissionRepository`
   - `CreatorCouponRepository`

4. **Frontend** (Agente 4)
   - Dashboard Admin
   - Dashboard Creator

---

## 📚 Documentos Relacionados

- `docs/CREATOR_PROGRAM_PLAN.md` - Plano completo de implementação
- `.agents/skills/backend-clean-arch-guard/SKILL.md` - Clean Architecture
- `.agents/skills/data-driven-testing/ddt.md` - Metodologia DDT

---

## ✅ Critério de Pronto (Agente 3)

- [x] DTOs criados
- [x] Controllers implementados
- [x] Mappers configurados
- [x] Testes de integração passando
- [x] Validação de segurança (RBAC)
- [ ] Services implementados (depende Agente 2)
- [ ] Domain models implementados (depende Agente 1)

---

**Status:** ✅ Concluído (API Layer)
**Próximo:** Aguardar implementação dos Services e Domain Models

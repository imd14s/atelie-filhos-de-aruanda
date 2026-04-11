# 📋 Affiliate Program - API Layer Documentation

## Visão Geral

Esta documentação descreve as APIs REST implementadas para o **Affiliate Program** no backend da aplicação.

---

## 📁 Estrutura de Pacotes

```
backend/src/main/java/com/atelie/ecommerce/
├── api/affiliate/
│   ├── AdminAffiliateController.java      # APIs administrativas
│   ├── AffiliateController.java            # APIs para affiliates
│   └── AffiliatePublicController.java      # APIs públicas
├── application/dto/affiliate/
│   ├── AffiliateDTO.java
│   ├── AffiliateRequest.java
│   ├── AffiliateApprovalRequest.java
│   ├── AffiliateCommissionDTO.java
│   ├── AffiliateMetricsDTO.java
│   ├── AffiliateSupportMessageDTO.java
│   ├── AffiliateCouponDTO.java
│   ├── AffiliateListResponseDTO.java
│   ├── AffiliateSupportMessageRequest.java
│   ├── AffiliateCommissionConfigRequest.java
│   └── AffiliateCouponConfigRequest.java
└── api/affiliate/mapper/
    ├── AffiliateMapper.java
    └── AffiliateCommissionMapper.java
```

---

## 🔐 Endpoints Implementados

### 1. Admin Affiliate Controller (`/api/admin/affiliates`)
**RBAC:** `ADMIN`

| Método | Endpoint | Descrição | Request | Response |
|--------|----------|-----------|---------|----------|
| `GET` | `/api/admin/affiliates` | Listar affiliates com filtros | - | `AffiliateListResponseDTO` |
| `GET` | `/api/admin/affiliates/{id}` | Detalhes do affiliate | - | `AffiliateDTO` |
| `POST` | `/api/admin/affiliates` | Criar affiliate | `AffiliateRequest` | `AffiliateDTO` |
| `PATCH` | `/api/admin/affiliates/{id}/approve` | Aprovar affiliate | `AffiliateApprovalRequest` | `AffiliateDTO` |
| `PATCH` | `/api/admin/affiliates/{id}/reject` | Rejeitar affiliate | - | `void` |
| `PATCH` | `/api/admin/affiliates/{id}/suspend` | Suspender affiliate | - | `void` |
| `PATCH` | `/api/admin/affiliates/{id}/reinstate` | Reativar affiliate | - | `void` |
| `PUT` | `/api/admin/affiliates/{id}/commission` | Alterar comissão | `AffiliateCommissionConfigRequest` | `void` |
| `PUT` | `/api/admin/affiliates/{id}/coupon` | Configurar cupom | `AffiliateCouponConfigRequest` | `void` |
| `GET` | `/api/admin/affiliates/{id}/commissions` | Extrato de comissões | - | `List<AffiliateCommissionDTO>` |
| `GET` | `/api/admin/affiliates/{id}/metrics` | Métricas do affiliate | - | `AffiliateMetricsDTO` |

### 2. Affiliate Controller (`/api/affiliate`)
**RBAC:** `AFFILIATE`

| Método | Endpoint | Descrição | Request | Response |
|--------|----------|-----------|---------|----------|
| `GET` | `/api/affiliate/dashboard` | Métricas do dashboard | - | `AffiliateMetricsDTO` |
| `GET` | `/api/affiliate/coupon` | Meus cupons | - | `AffiliateCouponDTO` |
| `GET` | `/api/affiliate/commissions` | Minhas comissões | - | `List<AffiliateCommissionDTO>` |
| `GET` | `/api/affiliate/metrics` | Minhas métricas | - | `AffiliateMetricsDTO` |
| `POST` | `/api/affiliate/support/message` | Enviar mensagem | `AffiliateSupportMessageRequest` | `AffiliateSupportMessageDTO` |
| `GET` | `/api/affiliate/support/messages` | Histórico de mensagens | - | `List<AffiliateSupportMessageDTO>` |

### 3. Affiliate Public Controller (`/api/affiliate`)
**RBAC:** `PUBLIC`

| Método | Endpoint | Descrição | Request | Response |
|--------|----------|-----------|---------|----------|
| `POST` | `/api/affiliate/apply` | Solicitar virar affiliate | `AffiliateRequest` | `AffiliateDTO` |
| `GET` | `/api/affiliate/{code}/validate` | Validar cupom | - | `void` |

---

## 📦 DTOs (Data Transfer Objects)

### AffiliateDTO
```java
public record AffiliateDTO(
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

### AffiliateRequest
```java
public record AffiliateRequest(
    UUID userId,
    String name,
    String email
)
```

### AffiliateApprovalRequest
```java
public record AffiliateApprovalRequest(
    UUID affiliateId,
    BigDecimal commissionRate,
    BigDecimal couponDiscountPercentage,
    String couponCode
)
```

### AffiliateMetricsDTO
```java
public record AffiliateMetricsDTO(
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

### AdminAffiliateControllerIntegrationTest
- ✅ `getAll_ShouldReturnEmptyList_WhenNoAffiliates`
- ✅ `getById_ShouldReturn404_WhenNotFound`
- ✅ `create_ShouldCreateAffiliate_WhenValidRequest`
- ✅ `create_ShouldReturn400_WhenInvalidRequest`
- ✅ `approveAffiliate_ShouldApprove_WhenValid`
- ✅ `rejectAffiliate_ShouldReject_WhenValid`
- ✅ `suspendAffiliate_ShouldSuspend_WhenValid`
- ✅ `reinstateAffiliate_ShouldReinstate_WhenValid`
- ✅ `updateCommission_ShouldUpdate_WhenValid`
- ✅ `updateCoupon_ShouldUpdate_WhenValid`
- ✅ `getCommissions_ShouldReturnList`
- ✅ `getMetrics_ShouldReturnMetrics`
- ✅ `getAll_ShouldReturn403_WhenNotAdmin`

### AdminAffiliateControllerSecurityTest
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
   - `AFFILIATE`: Acesso às APIs do affiliate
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

## 🔄 Fluxo de Status do Affiliate

```
PENDING → APPROVED (Admin aprova)
        → REJECTED (Admin rejeita)

APPROVED → SUSPENDED (Admin suspende)

SUSPENDED → APPROVED (Admin reativa)
```

---

## 📝 Próximos Passos

1. **Implementar Services** (Agente 2)
   - `AffiliateService`
   - `AffiliateCommissionService`
   - `AffiliateMetricsService`

2. **Implementar Domain Models** (Agente 1)
   - `Affiliate` entity
   - `AffiliateCommission` entity
   - `AffiliateCoupon` entity
   - `AffiliateSupportMessage` entity

3. **Implementar Repositories** (Agente 2)
   - `AffiliateRepository`
   - `AffiliateCommissionRepository`
   - `AffiliateCouponRepository`

4. **Frontend** (Agente 4)
   - Dashboard Admin
   - Dashboard Affiliate

---

## 📚 Documentos Relacionados

- `docs/AFFILIATE_PROGRAM_PLAN.md` - Plano completo de implementação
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

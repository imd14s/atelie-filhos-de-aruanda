# 🎯 Affiliate Program - Visão Global

## Visão Geral e Objetivo de Negócio

O **Affiliate Program** substitui o antigo "Creator Program" e permite que customers se tornem afiliados, recebendo cupons únicos para indicar produtos e ganhando comissão sobre vendas realizadas através de seus cupons. A gestão é feita exclusivamente pelo ADMIN, com dashboard dedicado para afiliados.

### Problemas Resolvidos

- Baixo engajamento orgânico nas vendas
- Falta de programa estruturado de indicação
- Dificuldade em rastrear origem de vendas
- Necessidade de validação manual de cupons de afiliado
- Sem transparência de comissões para afiliados

### Objetivos

1. Customer solicita afiliação ou ADMIN cria diretamente (relação 1:1 com User)
2. Gerar cupom único por afiliado com código personalizado
3. Rastrear todas as vendas originadas do cupom do afiliado
4. Calcular comissão sobre valor do produto (sem frete)
5. Liberar comissão com waiting period de 7 dias após entrega
6. Dashboard exclusivo para afiliados acompanharem métricas
7. ADMIN gerencia ciclo de vida (approve, reject, suspend, reinstate)

## Arquitetura / Fluxo

```mermaid
sequenceDiagram
    participant C as Customer
    participant A as Admin Dashboard
    participant B as Backend API
    participant AF as Affiliate Dashboard
    participant DB as Banco de Dados

    Note over C, B: Fluxo 1: Solicitação (PÚBLICO)
    C->>B: POST /api/affiliate/apply
    B->>DB: Cria Affiliate (PENDING)
    B-->>C: Confirmação

    Note over A, B: Fluxo 2: Aprovação (ADMIN)
    A->>B: GET /api/admin/affiliates?status=PENDING
    B-->>A: Lista de pendentes
    A->>B: POST /api/admin/affiliates/{id}/approve
    B->>DB: Status → APPROVED
    B->>DB: Cria Coupon (código único)
    B-->>A: AffiliateDTO

    Note over A, B: Fluxo 3: Criação Direta (ADMIN)
    A->>B: POST /api/admin/affiliates
    B->>DB: Cria User + Affiliate (APPROVED)
    B-->>A: AffiliateDTO

    Note over C, B: Fluxo 4: Checkout com Cupom
    C->>B: POST /api/checkout (couponCode)
    B->>DB: Valida cupom de afiliado
    B->>DB: Registra Comissão (PENDING)
    B->>DB: Cria Order

    Note over B, DB: Fluxo 5: Comissão
    B->>B: Webhook payment.approved
    B->>DB: Order → PAID
    B->>DB: Comissão → APPROVED (após 7 dias entrega)

    Note over A, B: Fluxo 6: Pagamento (ADMIN)
    A->>B: POST /api/admin/affiliates/{id}/commissions/{cId}/pay
    B->>DB: Comissão → PAID

    Note over AF, B: Fluxo 7: Dashboard Afiliado
    AF->>B: GET /api/affiliate/profile
    B-->>AF: Perfil + métricas
    AF->>B: GET /api/affiliate/metrics
    B-->>AF: Métricas consolidadas
```

## Projetos Envolvidos

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | AffiliateService, AffiliateCommissionService, AffiliateCouponService, AffiliateMetricsService |
| **dashboard (admin)** | CRUD, aprovação, comissões, métricas |
| **store (frontend)** | Aplicação, dashboard do afiliado, validação de cupom |
| **store (services)** | creatorService (getProfile, getMetrics, getCommissions, getCoupon), affiliatePublicService (applyForAffiliate, validateCoupon) |

## APIs REST

### Admin Affiliates (`/api/admin/affiliates`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/affiliates` | Listar afiliados (filtro por status) |
| GET | `/api/admin/affiliates/{id}` | Buscar afiliado por ID |
| POST | `/api/admin/affiliates` | Criar usuário + afiliado |
| PATCH | `/api/admin/affiliates/{id}` | Atualizar dados do afiliado |
| POST | `/api/admin/affiliates/{id}/approve` | Aprovar afiliado e configurar cupom |
| POST | `/api/admin/affiliates/{id}/reject` | Rejeitar solicitação |
| POST | `/api/admin/affiliates/{id}/suspend` | Suspender afiliado |
| POST | `/api/admin/affiliates/{id}/reinstate` | Reativar afiliado suspenso |
| PATCH | `/api/admin/affiliates/{id}/commission` | Atualizar taxa de comissão |
| PATCH | `/api/admin/affiliates/{id}/coupon` | Atualizar desconto do cupom |
| GET | `/api/admin/affiliates/{id}/commissions` | Extrato de comissões |
| POST | `/api/admin/affiliates/{id}/commissions/{commissionId}/pay` | Pagar comissão específica |
| POST | `/api/admin/affiliates/{id}/commissions/release` | Liberar comissões pendentes |
| GET | `/api/admin/affiliates/{id}/metrics` | Métricas do afiliado |
| GET | `/api/admin/affiliates/metrics` | Métricas consolidadas de todos afiliados |

### Affiliate Dashboard (`/api/affiliate`) - RBAC: AFFILIATE

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/affiliate/profile` | Perfil do afiliado logado |
| GET | `/api/affiliate/metrics` | Métricas do dashboard |
| GET | `/api/affiliate/commissions` | Extrato de comissões |
| GET | `/api/affiliate/coupon` | Detalhes do cupom ativo |
| POST | `/api/affiliate/support/message` | Enviar mensagem ao suporte |

### Affiliate Public (`/api/affiliate`) - Público / Authenticated

| Método | Endpoint | Descrição | Acesso |
|--------|----------|-----------|--------|
| POST | `/api/affiliate/apply` | Solicitar adesão ao programa | Público |
| GET | `/api/affiliate/{code}/validate` | Validar cupom de afiliado | Público |

### Catalog Coupon Validation (`/api/catalog/coupons`) - Público

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/catalog/coupons/validations` | Validar cupom no checkout |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `AffiliateService` | Ciclo de vida do afiliado (CRUD, status) |
| `AffiliateCommissionService` | Cálculo, liberação e pagamento de comissões |
| `AffiliateCouponService` | Geração e gestão de cupons de afiliado |
| `AffiliateMetricsService` | Métricas consolidadas por afiliado |
| `AdminAffiliateService` | Serviços administrativos (approve/reject/suspend) |

## Regras de Negócio

### 1. Relacionamento Customer ↔ Affiliate

- **1:1** - Um Customer pode ser no máximo um Affiliate
- Todo Affiliate é obrigatoriamente um Customer existente
- Apenas ADMIN pode criar ou promover Customer para Affiliate

### 2. Ciclo de Vida do Afiliado

```
pending → approved / rejected / suspended
suspended → approved (reinstate)
```

| Status | Descrição |
|--------|-----------|
| `pending` | Aguardando análise do admin |
| `approved` | Aprovado, cupom ativo, comissões habilitadas |
| `rejected` | Reprovado, volta a ser customer normal |
| `suspended` | Suspenso temporariamente, cupom desativado |

### 3. Cupom do Afiliado

- Código único gerado pelo sistema (ex: `AFILIADO123`)
- Desconto configurado pelo ADMIN (máximo configurável via `AFFILIATE_COUPON_MAX_DISCOUNT`)
- Válido para todos os produtos (configurável por afiliado)
- Uso ilimitado enquanto afiliado estiver `approved`
- Não acumulativo com outros cupons promocionais

### 4. Comissão e Pagamento

- **Base de cálculo**: Apenas valor do produto (frete não incluso)
- **Valor sobre**: Após aplicação do desconto do cupom
- **Waiting period**: 7 dias após entrega (política de devolução)
- **Liberação**: ADMIN pode liberar manualmente ou via endpoint de release
- **Pagamento**: ADMIN marca comissão como PAID individualmente

### 5. Métricas do Dashboard (Afiliado)

| Métrica | Descrição |
|---------|-----------|
| totalSales | Valor total de vendas via cupom |
| totalCommissions | Comissão acumulada total |
| pendingCommissions | Comissão aguardando waiting period |
| availableCommissions | Comissão disponível para pagamento |
| paidCommissions | Comissão já paga |
| totalOrders | Quantidade de pedidos |
| totalCouponsUsed | Quantidade de usos do cupom |
| conversionRate | Taxa de conversão |

## Security Considerations

- Apenas role ADMIN pode gerenciar afiliados
- Afiliado só acessa próprio dashboard (autenticado)
- Cupons validados contra auto-uso (afiliado não pode usar próprio cupom)
- Logs de auditoria para aprovações/rejeições
- Dados bancários criptografados em repouso

## Frontend Components

### Store (Frontend)

- **AffiliateApplyPage**: Formulário de solicitação de afiliação
- **AffiliateDashboardPage**: Dashboard com métricas, comissões, cupom
- **AffiliateSupportChat**: Canal de suporte do afiliado
- **affiliatePublicService**: applyForAffiliate, validateCoupon
- **creatorService**: getProfile, getMetrics, getCommissions, getCoupon, sendSupportMessage

### Dashboard Admin

- **AffiliateListPage**: Lista de afiliados com filtros (status)
- **AffiliateDetailPage**: Detalhes, ações (approve/reject/suspend/reinstate)
- **AffiliateCommissionPage**: Extrato e pagamento de comissões
- **AffiliateMetricsPage**: Métricas consolidadas

## Environment Variables

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `JWT_SECRET` | Secret para assinatura JWT | Sim |
| `AFFILIATE_COMMISSION_DEFAULT` | Taxa padrão de comissão (%) | Não |
| `AFFILIATE_COUPON_MAX_DISCOUNT` | Desconto máximo do cupom (%) | Não |

---

## Bloco para MASTER_INDEX.md

```markdown
### 🎯 Affiliate Program
- **Arquivo:** `docs/spec/affiliate-program.md`
- **Domínio:** Affiliate / Marketing
- **Descrição:** Programa de afiliados com gestão de afiliados, cupons únicos, comissões e dashboard dedicado
```

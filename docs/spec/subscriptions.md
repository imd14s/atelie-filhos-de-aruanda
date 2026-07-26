# 🔄 Subscriptions - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Subscriptions** permite a criação e gestão de assinaturas recorrentes (caixas mensais, planos de produtos). Suporta múltiplas frequências (semanal, quinzenal, mensal), personalização de produtos por ciclo, gestão de cupons por assinatura e integração com Mercado Pago para cobranças automáticas.

### Problemas Resolvidos

- Gestão manual de assinaturas recorrentes
- Dificuldade em rastrear histórico de cobranças
- Falta de flexibilidade para cliente personalizar produtos da caixa
- Perda de clientes por falha em pagamentos recorrentes
- Sem cupons exclusivos para assinantes

### Objetivos

1. CRUD de planos de assinatura (ADMIN)
2. Templates de produtos por plano (ADMIN)
3. Criação de assinatura pelo cliente (authenticated)
4. Gestão de status (ACTIVE, PAUSED, CANCELLED)
5. Cupons exclusivos por assinatura (validação e uso)
6. Personalização de produtos por ciclo
7. ADMIN visualiza assinaturas ativas

## Arquitetura / Fluxo

```mermaid
sequenceDiagram
    participant S as Store Frontend
    participant D as Dashboard Admin
    participant B as Backend API
    participant MP as Mercado Pago
    participant DB as Banco de Dados

    Note over D, B: Fluxo 1: Gestão de Planos (ADMIN)
    D->>B: POST /api/subscription-plans
    B->>DB: Cria plano
    D->>B: POST /api/subscription-plans/{planId}/templates
    B->>DB: Adiciona template de produtos

    Note over S, B: Fluxo 2: Visualização
    S->>B: GET /api/subscription-plans
    B-->>S: Planos disponíveis
    S->>B: GET /api/subscription-plans/{id}
    B-->>S: Detalhes do plano

    Note over S, B: Fluxo 3: Criação de Assinatura
    S->>B: POST /api/subscriptions
    B->>DB: Cria Subscription (PENDING)
    B->>MP: Cria pagamento inicial
    B-->>S: SubscriptionResponse

    Note over S, B: Fluxo 4: Gestão do Usuário
    S->>B: GET /api/subscriptions/my
    B-->>S: Lista de assinaturas
    S->>B: PATCH /api/subscriptions/{id}/status
    B->>DB: Atualiza status

    Note over S, B: Fluxo 5: Cupons
    S->>B: GET /api/subscriptions/{id}/coupons
    B-->>S: Cupons disponíveis
    S->>B: POST /api/subscriptions/{id}/coupons/validate
    B-->>S: Cupom válido
    S->>B: POST /api/subscriptions/{id}/coupons/{code}/use
    B->>DB: Marca como usado

    Note over S, B: Fluxo 6: Personalização
    S->>B: POST /api/subscription-customizations/{id}/customize
    B->>DB: Salva personalização

    Note over D, B: Fluxo 7: Admin
    D->>B: GET /api/admin/subscriptions/active
    B-->>D: Assinaturas ativas
```

## Projetos Envolvidos

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | SubscriptionPlanService, UserSubscriptionService, SubscriptionCouponService, SubscriptionCustomizationService |
| **store (frontend)** | Página de planos, criação e gestão de assinatura, personalização |
| **dashboard (admin)** | CRUD de planos e templates, visualização de assinantes ativos |

## APIs REST

### Subscription Plans (`/api/subscription-plans`) - Público (GET) / ADMIN (CRUD)

| Método | Endpoint | Descrição | Acesso |
|--------|----------|-----------|--------|
| GET | `/api/subscription-plans` | Listar planos disponíveis | Público |
| GET | `/api/subscription-plans/{id}` | Detalhes do plano | Público |
| POST | `/api/subscription-plans` | Criar plano | ADMIN |
| PUT | `/api/subscription-plans/{id}` | Atualizar plano | ADMIN |
| DELETE | `/api/subscription-plans/{id}` | Remover plano | ADMIN |

### Plan Templates (`/api/subscription-plans/{planId}/templates`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/subscription-plans/{planId}/templates` | Listar templates do plano |
| POST | `/api/subscription-plans/{planId}/templates` | Criar template |
| PUT | `/api/subscription-plans/{planId}/templates/{id}` | Atualizar template |
| DELETE | `/api/subscription-plans/{planId}/templates/{id}` | Remover template |

### User Subscriptions (`/api/subscriptions`) - Authenticated

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/subscriptions/my` | Listar assinaturas do usuário |
| POST | `/api/subscriptions` | Criar nova assinatura |
| PATCH | `/api/subscriptions/{id}/status` | Atualizar status (ACTIVE/PAUSED/CANCELLED) |

### Subscription Coupons (`/api/subscriptions/{subscriptionId}/coupons`) - Authenticated

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/subscriptions/{subscriptionId}/coupons` | Listar cupons da assinatura |
| POST | `/api/subscriptions/{subscriptionId}/coupons/validate` | Validar cupom |
| POST | `/api/subscriptions/{subscriptionId}/coupons/{code}/use` | Usar cupom |

### Subscription Customizations (`/api/subscription-customizations/{subscriptionId}`) - Authenticated

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/subscription-customizations/{subscriptionId}/templates` | Templates disponíveis |
| GET | `/api/subscription-customizations/{subscriptionId}/calculate` | Calcular preço personalizado |
| POST | `/api/subscription-customizations/{subscriptionId}/customize` | Salvar personalização |
| POST | `/api/subscription-customizations/{subscriptionId}/confirm` | Confirmar personalização |

### Admin Subscriptions (`/api/admin/subscriptions`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/subscriptions/active` | Listar assinaturas ativas |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `SubscriptionPlanService` | CRUD de planos de assinatura |
| `UserSubscriptionService` | Ciclo de vida da assinatura do usuário |
| `SubscriptionCouponService` | Geração e gestão de cupons por assinatura |
| `SubscriptionCustomizationService` | Personalização de produtos por ciclo |
| `SubscriptionPriceCalculator` | Cálculo de preços com frequência e personalização |
| `SubscriptionRenewalService` | Processamento de renovações |

## Regras de Negócio

### 1. Status da Assinatura

```
PENDING → ACTIVE (após confirmação)
ACTIVE → PAUSED → ACTIVE
ACTIVE → CANCELLED
```

| Status | Descrição |
|--------|-----------|
| `PENDING` | Aguardando confirmação/pagamento inicial |
| `ACTIVE` | Ativa, cobranças recorrentes normais |
| `PAUSED` | Pausada pelo usuário, sem cobranças |
| `CANCELLED` | Cancelada (não retornável a ACTIVE) |

### 2. Planos

- Cada plano tem: nome, descrição, frequência, valor base
- Frequências: WEEKLY, BIWEEKLY, MONTHLY
- Planos podem ter templates de produtos (itens padrão)

### 3. Templates

- Templates definem os produtos padrão de um plano
- ADMIN gerencia templates por plano
- Usuário pode personalizar substituindo produtos

### 4. Cupons por Assinatura

- Planos do tipo `COUPON_PACK` geram cupons mensais
- Cupons têm validade configurável
- Apenas um uso por cupom
- Desconto percentual ou fixo

### 5. Personalização

- Usuário seleciona produtos da lista do plano
- Deadline de personalização: 3 dias antes do billing
- Se não personalizado, itens padrão (template) são enviados
- Preço recalculado com base nos produtos selecionados

## Request / Response Examples

### POST /api/subscriptions
```json
{
  "planId": "uuid-plano",
  "paymentMethodId": "card-token-ou-pix",
  "addressId": "uuid-endereco",
  "customization": {
    "productIds": ["uuid-prod1", "uuid-prod2"]
  }
}
```

### PATCH /api/subscriptions/{id}/status
```json
{
  "status": "PAUSED"
}
```

## Frontend Components

### Store (Frontend)

- **PlansPage**: Lista de planos disponíveis
- **PlanDetailPage**: Detalhes do plano, botão de assinar
- **SubscriptionListPage**: Minhas assinaturas
- **SubscriptionDetailPage**: Detalhes, pause/cancel, cupons
- **SubscriptionCustomizationPage**: Personalização de produtos
- **subscriptionService**: getPlans, getPlan, getUserSubscriptions, calculatePrice, subscribe, pause/resume/cancel

### Dashboard Admin

- **PlansManagementPage**: CRUD de planos e templates
- **ActiveSubscriptionsPage**: Lista de assinaturas ativas

## Security Considerations

- Usuário só acessa próprias assinaturas (GET /api/subscriptions/my)
- Status update validado (CANCELLED não retorna a ACTIVE)
- ADMIN visualiza apenas assinaturas ativas via endpoint específico
- Cupons validados contra expiração e uso duplicado

## Environment Variables

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `MERCADO_PAGO_ACCESS_TOKEN` | Token acesso MP | Sim |
| `SUBSCRIPTION_DEFAULT_FREQUENCY` | Frequência padrão | Não |

---

## Bloco para MASTER_INDEX.md

```markdown
### 🔄 Subscriptions
- **Arquivo:** `docs/spec/subscriptions.md`
- **Domínio:** Subscription
- **Descrição:** Gestão de assinaturas recorrentes, planos, templates, cupons e personalização de produtos
```

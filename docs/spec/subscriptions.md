# 🔄 Subscriptions - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Subscriptions** permite a criação e gestão de assinaturas recorrentes (caixas mensais, planos de produtos). Suporta múltiplas frequências (semanal, quinzenal, mensal), gestão de cupons por assinatura, e integração com Mercado Pago para cobranças automática.

### Problemas Resolvidos

- Gestão manual de assinaturas recorrentes
- Dificuldade em rastrear histórico de cobranças
- Falta de flexibilidade em mudar produtos da caixa
- Perda de clientes por falha em pagamentos

### Objetivos

1. Criar assinaturas com diferentes frequências
2. Gerenciar status (ativa, pausada, cancelada)
3. Gerar cupons mensais para assinantes
4. Processar cobranças automaticamente via Mercado Pago
5. Permitir personalização de produtos por caixa

## Fluxo de Integração

```mermaid
sequenceDiagram
    participant F as Frontend (Loja)
    participant D as Dashboard Admin
    participant B as Backend API
    participant MP as Mercado Pago
    participant DB as Banco de Dados

    Note over F, B: Fluxo 1: Criar Assinatura
    F->>B: POST /api/subscriptions
    B->>MP: Cria customer + registra cartão
    B->>DB: Cria Subscription (PENDING)
    B->>MP: Cria preapproval (pagamento recorrente)
    B-->>F: SubscriptionResponse

    Note over F, B: Fluxo 2: Gestão Usuário
    F->>B: GET /api/subscriptions/my
    B-->>F: Lista de assinaturas
    F->>B: PATCH /api/subscriptions/{id}/status?status=PAUSE
    B->>DB: Subscription → PAUSED

    Note over MP, B: Fluxo 3: Cobrança Recorrente
    MP->>B: POST /api/webhooks/mercado-pago/subscription
    B->>DB: Subscription.payment_status = PAID
    B->>DB: Cria SubscriptionOrder para próxima entrega
    B->>F: Notifica usuário (email/push)

    Note over D, B: Fluxo 4: Gestão Admin
    D->>B: GET /api/admin/subscriptions
    D->>B: PATCH /api/admin/subscriptions/{id}
    D->>B: GET /api/admin/subscription-plans
```

## Projetos Envolvidos

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | UserSubscriptionService, SubscriptionPlanService, SubscriptionRenewalService |
| **frontend (loja)** | Página de assinaturas, gestão de planos |
| **dashboard-admin** | Gestão de planos, listagem de assinantes |

## APIs REST

### User Subscription (`/api/subscriptions`) - RBAC: CUSTOMER

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/subscriptions/my` | Listar minhas assinaturas |
| POST | `/api/subscriptions` | Criar nova assinatura |
| PATCH | `/api/subscriptions/{id}/status` | Pausar/Ativar/Cancelar |

### Subscription Coupons (`/api/subscription-coupons`) - RBAC: CUSTOMER

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/subscription-coupons/{subscriptionId}` | Listar cupons |
| POST | `/api/subscription-coupons/{subscriptionId}/validate` | Validar cupom |
| POST | `/api/subscription-coupons/{subscriptionId}/{code}/use` | Usar cupom |

### Subscription Plans (`/api/subscription-plans`) - RBAC: PUBLIC (read), ADMIN (write)

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/subscription-plans` | Listar planos disponíveis |
| POST | `/api/subscription-plans` | Criar plano (ADMIN) |
| PUT | `/api/subscription-plans/{id}` | Atualizar plano (ADMIN) |
| DELETE | `/api/subscription-plans/{id}` | Remover plano (ADMIN) |

### Subscription Admin (`/api/admin/subscriptions`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/subscriptions` | Listar todas assinaturas |
| GET | `/api/admin/subscriptions/{id}` | Detalhes da assinatura |
| PATCH | `/api/admin/subscriptions/{id}` | Atualizar assinatura |

### Subscription Customization (`/api/subscription-customizations`) - RBAC: CUSTOMER

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/subscription-customizations/{subscriptionId}/customization` | Opções de personalização |
| POST | `/api/subscription-customizations/{subscriptionId}/customize` | Personalizar produtos |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `UserSubscriptionService` | Gestão do ciclo de vida da assinatura |
| `SubscriptionPlanService` | Gestão de planos de assinatura |
| `SubscriptionRenewalService` | Processamento de renovações |
| `SubscriptionCouponService` | Geração e gestão de cupons |
| `SubscriptionCustomizationService` | Personalização de produtos |
| `SubscriptionPriceCalculator` | Cálculo de preços com frequência |

## Regras de Negócio

### 1. Status da Assinatura

```
PENDING → ACTIVE (após primeiro pagamento)
        → PAUSED (pelo usuário)
        → CANCELLED (pelo usuário ou admin)

ACTIVE → PAUSED → ACTIVE
       → CANCELLED
```

### 2. Frequência e Descontos

| Frequência | Intervalo | Desconto |
|------------|-----------|----------|
| WEEKLY | 7 dias | 5% |
| BIWEEKLY | 15 dias | 10% |
| MONTHLY | 30 dias | 15% |

### 3. Cupons por Assinatura

- Planos do tipo `COUPON_PACK` geram cupons mensais automaticamente
- Cupons têm validade de 30 dias
- Desconto pode ser percentual ou fixo

### 4. Personalização

- Usuário pode selecionar produtos da lista do plano
- Deadline de personalização: 3 dias antes do billing
- Se não personalizado, itens padrão são enviados

### 5. Endereço

- Suporta endereço fixo ou dinâmico (atualiza do perfil)
- Validação de CEP via J3Flex

## Variáveis de Ambiente

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `MERCADO_PAGO_ACCESS_TOKEN` | Token acesso MP | Sim |
| `SUBSCRIPTION_DEFAULT_FREQUENCY` | Frequência padrão | Não |

## Testes DDT

### Cenários de Sucesso
- [CF] Criar assinatura com dados válidos
- [CF] Listar assinaturas do usuário
- [CF] Pausar e reativar assinatura
- [CF] Validar e usar cupom

### Cenários de Falha
- [FE] CardToken inválido
- [FE] CEP fora da área de entrega
- [FE] Plano inativo
- [SA] Usuário tenta acessar assinatura de outro

---

## Bloco para MASTER_INDEX.md

```markdown
### 🔄 Subscriptions
- **Arquivo:** `docs/spec/subscriptions.md`
- **Domínio:** Subscription
- **Descrição:** Gestão de assinaturas recorrentes, planos, cupons e personalização
```

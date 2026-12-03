# 📊 Analytics & Dashboard - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Analytics & Dashboard** é responsável pela coleta, agregação e análise de métricas de negócio. Fornece dashboards administrativos com insights sobre vendas, clientes, produtos, funil de conversão, retenção e perfil demográfico. Eventos analíticos são rastreados publicamente a partir da loja (frontend store) e consultados via endpoints protegidos.

### Problemas Resolvidos

- Falta de visibilidade sobre métricas de negócio em tempo real
- Dificuldade em analisar performance de produtos e campanhas
- Sem dados demográficos de clientes para tomada de decisão
- Funil de conversão não mapeado
- Impossibilidade de rastrear eventos de navegação

### Objetivos

1. Dashboard consolidado com métricas gerais
2. Funil de conversão (visitantes → compra)
3. Performance de produtos (mais vendidos, receita)
4. Métricas de retenção e LTV
5. Perfil demográfico dos clientes
6. Rastreamento de eventos analíticos via store
7. Métricas de marketing (campanhas, newsletters)

## Arquitetura / Fluxo

```mermaid
sequenceDiagram
    participant S as Store Frontend
    participant B as Backend API
    participant A as AnalyticsService
    participant DB as Banco de Dados
    participant D as Dashboard Admin

    Note over S, B: Coleta de Eventos (Público)
    S->>B: POST /api/analytics/events
    B->>A: trackEvent(type, data, sessionId)
    A->>DB: Salva AnalyticsEvent

    Note over D, A: Consulta de Métricas (ADMIN)
    D->>B: GET /api/analytics/dashboard
    B->>A: Aggrega métricas do período
    A->>DB: totalOrders, totalRevenue, avgTicket...
    B-->>D: DashboardMetricsResponse

    D->>B: GET /api/analytics/funnel
    B->>A: Calcula funil
    A->>DB: visitors, productViews, addToCart...
    B-->>D: FunnelResponse

    D->>B: GET /api/analytics/product-performance
    B-->>D: Lista produtos + vendas

    D->>B: GET /api/analytics/retention
    B-->>D: Cohort, LTV, repeatRate

    D->>B: GET /api/analytics/customer-profile
    B-->>D: Perfil demográfico

    Note over B, DB: Dashboard Público
    S->>B: GET /api/dashboard/summary
    B-->>S: Métricas públicas resumidas
```

## Projetos Envolvidos

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | AnalyticsService, DashboardService, MarketingMetricsService, eventos assíncronos |
| **store (frontend)** | Disparo de eventos analíticos (analyticsService.trackEvent) |
| **dashboard (admin)** | Visualização de métricas, funil, performance, demografia |

## APIs REST

### Analytics (`/api/analytics`) - GETs: ADMIN, POST events: Público

| Método | Endpoint | Descrição | Acesso |
|--------|----------|-----------|--------|
| POST | `/api/analytics/events` | Registrar evento analítico | Público |
| GET | `/api/analytics/dashboard` | Métricas gerais do dashboard | ADMIN |
| GET | `/api/analytics/funnel` | Funil de conversão | ADMIN |
| GET | `/api/analytics/retention` | Métricas de retenção | ADMIN |
| GET | `/api/analytics/customer-profile` | Perfil do cliente (query params) | ADMIN |
| GET | `/api/analytics/performance` | Métricas de performance | ADMIN |
| GET | `/api/analytics/product-performance` | Performance de produtos | ADMIN |
| GET | `/api/analytics/demographics` | Métricas demográficas | ADMIN |

### Dashboard (`/api/dashboard`)

| Método | Endpoint | Descrição | Acesso |
|--------|----------|-----------|--------|
| GET | `/api/dashboard/summary` | Sumário público de métricas | Público |
| GET | `/api/dashboard/automation/status` | Status de automações | Público |
| GET | `/api/dashboard/products` | Gestão de produtos | ADMIN |

### Bloco financeiro do Resumo (`/api/admin/finance/summary`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/finance/summary?period=7d\|30d\|90d` | VGV, lucro estimado, despesas, resultado, margem média, série diária e canais |

- O Resumo do painel consome **a mesma fonte** do módulo financeiro; não recalcula margem nem VGV no frontend.
- `previousPeriodTotals` traz a janela imediatamente anterior para o comparativo percentual exibido nos cards.
- O lucro do site só é estimado quando a margem do site está configurada; caso contrário vem zerado e o painel sinaliza "Margem do site não configurada".

### Marketing Metrics (`/api/marketing/metrics`) - Público

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/marketing/metrics` | Métricas de marketing |

### Settings Analytics (`/api/settings/analytics`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/settings/analytics` | Configurações de analytics |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `AnalyticsService` | Coleta e agregação de métricas |
| `DashboardService` | Dados para dashboard administrativo e público |
| `AdminDashboardService` | Métricas consolidadas admin |
| `MarketingMetricsService` | Métricas de marketing |

## Regras de Negócio

### 1. Tipos de Eventos Analíticos

| Evento | Descrição | Disparado por |
|--------|-----------|---------------|
| `VIEW_PRODUCT` | Visualização de produto | Store (product page) |
| `ADD_TO_CART` | Adição ao carrinho | Store (cart) |
| `CHECKOUT_START` | Início de checkout | Store (checkout) |
| `PURCHASE` | Compra finalizada | Backend (após pagamento) |
| `SUBSCRIPTION_START` | Início de assinatura | Backend (subscription) |
| `NEWSLETTER_SIGNUP` | Inscrição na newsletter | Store (newsletter form) |

### 2. Dashboard Metrics

| Métrica | Descrição |
|---------|-----------|
| `totalOrders` | Total de pedidos no período |
| `totalRevenue` | Receita total |
| `averageTicket` | Ticket médio |
| `newCustomers` | Novos clientes |
| `conversionRate` | Taxa de conversão |

### 3. Funil de Conversão

```
Visitantes → Visualização Produto → Adição Carrinho → Checkout → Compra
```

- Calculado por período (início/fim query params)
- Percentual em cada etapa

### 4. Retenção

- Clientes que voltaram a comprar (repeat rate)
- Tempo médio entre compras
- LTV (Lifetime Value)

### 5. Demografia

- Distribuição por idade
- Localização geográfica
- Fontes de tráfego

## Request / Response Examples

### GET /api/analytics/dashboard
```json
{
  "totalOrders": 1250,
  "totalRevenue": 156250.00,
  "averageTicket": 125.00,
  "newCustomers": 85,
  "conversionRate": 3.2,
  "period": "2026-04-01 to 2026-04-15"
}
```

### GET /api/analytics/funnel
```json
{
  "visitors": 10000,
  "productViews": 4500,
  "addToCart": 1200,
  "checkout": 450,
  "purchases": 320,
  "conversionRate": 3.2
}
```

### POST /api/analytics/events
```json
{
  "event": "VIEW_PRODUCT",
  "data": { "productId": "uuid", "categoryId": "uuid" },
  "sessionId": "session-uuid"
}
```

## Frontend Components

### Store (Frontend)

- **AnalyticsTracker**: Hook/Service que dispara eventos automáticos
- `analyticsService.trackEvent(event, data)` chamado em páginas de produto, carrinho, checkout

### Dashboard Admin

- **DashboardPage**: Métricas gerais (cards de totalOrders, revenue, etc.)
- **FinanceSummarySection**: Cards de VGV, resultado, despesas e margem, comparativo com período anterior e série diária alimentados por `/api/admin/finance/summary`
- **FunnelChart**: Visualização do funil de conversão
- **ProductPerformanceTable**: Tabela de performance de produtos
- **RetentionChart**: Gráfico de retenção
- **DemographicsPanel**: Painel demográfico

## Security Considerations

- Todos os GETs de analytics exigem role ADMIN
- POST de eventos é público mas deve ter rate limiting
- Eventos não contêm dados pessoais identificáveis (apenas sessionId)
- Configurações de analytics protegidas por role ADMIN

## Environment Variables

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `ANALYTICS_RETENTION_DAYS` | Dias de retenção de eventos | Não |
| `ANALYTICS_CACHE_MINUTES` | Cache de métricas (minutos) | Não |

---

## Bloco para MASTER_INDEX.md

```markdown
### 📊 Analytics & Dashboard
- **Arquivo:** `docs/spec/analytics.md`
- **Domínio:** Analytics
- **Descrição:** Métricas, dashboards, funil de conversão, retenção, demografia e rastreamento de eventos
```

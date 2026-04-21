# 📊 Analytics & Dashboard - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Analytics & Dashboard** é responsável pela coleta, agregação e análise de métricas de negócio para dashboards administrativos. Fornece insights sobre vendas, clientes, produtos e conversão.

### Problemas Resolvidos

- Falta de visibilidade sobre métricas de negócio
- Dificuldade em analisar performance de produtos
- Sem dados demográficos de clientes
- Não havia funil de conversão

### Objetivos

1. Dashboard consolidado de métricas gerais
2. Métricas demográficas de clientes
3. Funil de conversão
4. Performance de produtos
5. Métricas de retenção
6. Rastreamento de eventos analíticos

## Fluxo de Integração

```mermaid
sequenceDiagram
    participant B as Backend
    participant A as AnalyticsService
    participant DB as Banco de Dados
    participant D as Dashboard Admin

    Note over B, A: Coleta de Dados
    B->>A: trackEvent(event)
    A->>DB: AnalyticsEvent (VIEW_PRODUCT, ADD_TO_CART, etc)

    Note over D, A: Dashboard
    D->>A: GET /api/analytics/dashboard
    A->>DB: Agrega métricas
    A-->>D: DashboardMetricsResponse

    Note over D, A: Products
    D->>A: GET /api/analytics/products/top
    A-->>D: Lista de produtos mais vendidos

    Note over D, A: Funil
    D->>A: GET /api/analytics/funnel
    A-->>D: Dados do funil de conversão
```

## APIs REST

### Analytics Dashboard (`/api/analytics`) - RBAC: ADMIN (GETs) / Público (POST)

> **Implementação:** Todos os `@GetMapping` possuem `@PreAuthorize("hasRole('ADMIN')")`.
> O `POST /events` permanece público para a loja registrar eventos de navegação.

| Método | Endpoint | Descrição | Acesso |
|--------|----------|-----------|--------|
| GET | `/api/analytics/dashboard` | Métricas gerais do dashboard | ADMIN |
| GET | `/api/analytics/demographics` | Métricas demográficas | ADMIN |
| GET | `/api/analytics/funnel` | Funil de conversão | ADMIN |
| GET | `/api/analytics/performance` | Métricas de performance | ADMIN |
| GET | `/api/analytics/product-performance` | Performance de produtos | ADMIN |
| GET | `/api/analytics/retention` | Métricas de retenção | ADMIN |
| GET | `/api/analytics/customer-profile` | Perfil do cliente (por query) | ADMIN |
| POST | `/api/analytics/events` | Registrar evento | Público |

### Dashboard (`/api/dashboard`) - RBAC: ADMIN, EMPLOYEE

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/dashboard/metrics` | Métricas do dashboard |
| GET | `/api/dashboard/products` | Gestão de produtos |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `AnalyticsService` | Coleta e agregação de métricas |
| `DashboardService` | Dados para dashboard administrativo |
| `AdminDashboardService` | Métricas consolidadas admin |
| `MarketingMetricsService` | Métricas de marketing |

## Regras de Negócio

### 1. Tipos de Eventos

| Evento | Descrição |
|--------|-----------|
| `VIEW_PRODUCT` | Visualização de produto |
| `ADD_TO_CART` | Adição ao carrinho |
| `CHECKOUT_START` | Início de checkout |
| `PURCHASE` | Compra finalizada |
| `SUBSCRIPTION_START` | Início de assinatura |
| `NEWSLETTER_SIGNUP` | Inscrição na newsletter |

### 2. Dashboard Metrics

- Total de pedidos (período)
- Receita total
- Ticket médio
- Novos clientes
- Taxa de conversão
- Produtos mais vendidos

### 3. Funil de Conversão

```
Visitantes → Visualização Produto → Adição Carrinho → Checkout → Compra
```

- Calculado por período
- Percentual em cada etapa

### 4. Retenção

- Clientes que voltaram a comprar
- Tempo médio entre compras
- LTV (Lifetime Value)

### 5. Demografia

- Distribuição por idade
- Localização geográfica
- Gênero
- Fontes de tráfego

## Request/Response Examples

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

## Variáveis de Ambiente

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `ANALYTICS_RETENTION_DAYS` | Dias de retenção de eventos | Não |
| `ANALYTICS_CACHE_MINUTES` | Cache de métricas | Não |

## Testes DDT

### Cenários de Sucesso
- [CF] Dashboard com dados reais
- [CF] Funil calculado corretamente
- [CF] Top products ordenado por vendas
- [CF] Eventos registrados

### Cenários de Falha
- [FE] Período inválido
- [FI] Banco de dados indisponível

---

## Bloco para MASTER_INDEX.md

```markdown
### 📊 Analytics & Dashboard
- **Arquivo:** `docs/spec/analytics.md`
- **Domínio:** Analytics
- **Descrição:** Métricas, dashboards, funil de conversão e rastreamento de eventos
```

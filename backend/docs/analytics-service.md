# Especificação: AnalyticsService (Serviço de Análises)

## 1. Objetivo
Serviço de aplicação para coleta, agregação e análise de métricas de negócio do e-commerce. Fornece dados para dashboards administrativos incluindo métricas demográficas, funil de conversão, performance de produtos e retenção de clientes.

## 2. Localização no Projeto
```
backend/src/main/java/com/atelie/ecommerce/
├── application/service/analytics/
│   └── AnalyticsService.java
├── domain/analytics/model/
│   ├── DashboardMetricsResponse.java
│   ├── DemographicMetricsResponse.java
│   ├── FunnelMetricsResponse.java
│   ├── PerformanceMetricsResponse.java
│   ├── ProductPerformanceResponse.java
│   ├── RetentionMetricsResponse.java
│   ├── CustomerProfileResponse.java
│   ├── CustomerFavoriteItem.java
│   ├── CustomerCartItem.java
│   └── MetricEntry.java
└── api/analytics/
    └── AnalyticsController.java
```

## 3. Tecnologias e Plugins
- **Framework:** Spring Boot 3.x
- **Métricas:** Micrometer (Prometheus)
- **Persistência:** JPA/Hibernate
- **Paginação:** Spring Data

## 4. Dependências Relacionadas
- `OrderRepository` (Repositório de pedidos)
- `JpaProductRepository` (Produtos)
- `JpaCartRepository` (Carrinhos)
- `JpaUserRepository` (Usuários)
- `JpaAnalyticsEventRepository` (Eventos analíticos)
- `MeterRegistry` (Métricas)

## 5. Contrato de Interface (API)

### Principais Métodos

| Método | Retorno | Descrição |
|--------|---------|-----------|
| `getDashboardMetrics(LocalDateTime, LocalDateTime)` | DashboardMetricsResponse | Métricas gerais do dashboard |
| `getDemographics()` | DemographicMetricsResponse | Métricas demográficas de usuários |
| `getFunnelMetrics(LocalDateTime, LocalDateTime)` | FunnelMetricsResponse | Funil de conversão |
| `getPerformanceMetrics(String period)` | PerformanceMetricsResponse | Métricas de performance |
| `getTopProducts(int limit, String period)` | List<ProductPerformanceResponse> | Produtos mais vendidos |
| `getRetentionMetrics()` | RetentionMetricsResponse | Métricas de retenção |
| `getCustomerProfile(String customerId)` | CustomerProfileResponse | Perfil do cliente |
| `trackEvent(AnalyticsEventRequest)` | void | Registra evento analítico |

---

### DashboardMetricsResponse

```json
{
  "totalSales": 125000.00,
  "totalOrders": 450,
  "averageTicket": 277.78,
  "activeProducts": 120,
  "salesByDate": [
    {"date": "2026-04-01", "value": 15000.00},
    {"date": "2026-04-02", "value": 18000.00}
  ],
  "topProducts": [
    {"name": "Vestido Floral", "quantity": 45},
    {"name": "Saia Midi", "quantity": 38}
  ]
}
```

### FunnelMetricsResponse

```json
{
  "productViews": 15000,
  "cartsCreated": 2500,
  "ordersCreated": 850,
  "ordersPaid": 720,
  "conversionRate": 4.8
}
```

### DemographicMetricsResponse

```json
{
  "loggedUsers": 3200,
  "guestUsers": 5800,
  "countries": [{"name": "Brasil", "count": 8900}],
  "states": [{"name": "SP", "count": 3200}, {"name": "RJ", "count": 1800}],
  "devices": [{"name": "Mobile", "count": 6500}, {"name": "Desktop", "count": 2500}],
  "browsers": [{"name": "Chrome", "count": 7200}],
  "ageGroups": [{"name": "25-34", "count": 3500}],
  "genderGroups": [{"name": "Feminino", "count": 7800}]
}
```

### RetentionMetricsResponse

```json
{
  "newUsers": 450,
  "returningUsers": 2800,
  "retentionRate": 86.15,
  "avgOrdersPerUser": 3.2,
  "customerLifetimeValue": 850.00
}
```

## 6. Testes e Garantia de Qualidade

### Testes Unitários
- **Cenário:** Calculo de taxa de conversão
  - Given: 1000 visualizações, 50 pedidos
  - When: getFunnelMetrics() calculado
  - Then: conversionRate = 5.0%

- **Cenário:** Métricas com período vazio
  - Given: Período sem dados
  - When: getDashboardMetrics() chamado
  - Then: Retorna zeros/valores default

### Testes de Integração
- `AnalyticsServiceDDTTest` - Data-driven tests para métricas

### Problemas Conhecidos (Auditoria)
- **Refatoração:** DTOs movidos de `api.analytics.dto` para `domain.analytics.model`
- **Violação CA:** 13 imports de API encontrados - corrigidos

## 7. Credenciais e Variáveis de Ambiente

> **Nota:** O AnalyticsService não requer credenciais. Os dados são extraídos diretamente do banco de dados através dos repositórios JPA.

### Fontes de Dados
| Repositório | Dados acessados |
|--------------|------------------|
| `JpaOrderRepository` | Pedidos, itens, status |
| `JpaProductRepository` | Produtos, variantes |
| `JpaUserRepository` | Usuários, perfis |
| `JpaAnalyticsEventRepository` | Eventos de analytics |
| `JpaCartRepository` | Carrinhos |
| `JpaProductViewHistoryRepository` | Histórico de visualizações |
| `JpaProductFavoriteRepository` | Favoritos |

### Métricas Internas
O `MeterRegistry` é utilizado apenas para coletar métricas internas de performance do serviço (contadores, timers), sem necessidade de credenciais externas.

---

## Bloco para MASTER_INDEX.md

```markdown
### 📊 Analytics Service (Análises)
- **Arquivo:** `spec/backend/analytics-service.md`
- **Domínio:** Analytics
- **Descrição:** Serviço de métricas e análises para dashboards administrativos
```
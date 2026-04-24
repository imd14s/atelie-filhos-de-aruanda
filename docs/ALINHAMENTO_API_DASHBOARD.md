# Alinhamento de APIs: Dashboard Admin vs Backend

Este documento mapeia as chamadas de API realizadas pelo projeto `dashboard-admin` para os respectivos Controllers no `backend`, seguindo a hierarquia definida em [HIERARQUIA_PROJETO.md](./HIERARQUIA_PROJETO.md).

## Configuração Base
- **Frontend Base URL**: `${VITE_API_URL}/api` (configurado em `axios.ts`)
- **Backend Base Path**: `/api` (configurado via Spring context path ou prefixo de controller)

---

## 🗺️ Mapa de Chamadas API

| Serviço Frontend (TS) | Endpoint Base | Controller Backend (Java) | Observações |
| :--- | :--- | :--- | :--- |
| **AnalyticsService** | `/analytics` | `AnalyticsController` | Métricas de dashboard, funil e performance. |
| **ProductService** | `/admin/products` | `ProductController` / `ProductManagementController` | Gestão de catálogo (CRUD, variantes, imagens). |
| **OrderService** | `/orders` / `/admin/orders` | `OrderController` / `AdminOrderController` | Listagem, status, reembolsos e logística. |
| **UserService** | `/admin/users` | `AdminUserController` | Gestão de funcionários e clientes. |
| **CategoryService** | `/categories` / `/admin/categories` | `CategoryController` | Gestão de categorias do catálogo. |
| **ReviewService** | `/admin/reviews` | `AdminReviewController` | Moderação e resposta de avaliações. |
| **MarketingService** | `/admin/marketing` | `CouponController` / `AbandonedCartController` | Cupons, carrinhos abandonados e newsletter. |
| **affiliateAdminService** | `/admin/affiliates` | `AdminAffiliateController` | Gestão de afiliados e comissões. |
| **subscriptionService** | `/admin/subscriptions` | `AdminSubscriptionController` | Gestão de planos e assinaturas recorrentes. |
| **MediaService** | `/media` | `MediaController` | Upload e gestão de arquivos de mídia. |
| **AuditService** | `/admin/audit` | `AuditController` | Logs de atividades administrativas. |
| **BlogService** | `/admin/blog` | `AdminBlogController` | Gestão de posts, categorias e comentários do blog. |
| **StockAlertService** | `/admin/configs` | `AdminConfigController` | Configurações de alertas de estoque. |
| **FiscalIntegrationService**| `/fiscal` | `FiscalController` | Integração com emissão de notas fiscais. |
| **TenantService** | `/admin/tenants` | `AdminController` | Gestão de instâncias/inquilinos. |

---

## 🔍 Alinhamento de Endpoints Específicos (Exemplos)

### 1. Analytics & Dashboard
- **Frontend**: `GET /analytics/dashboard?period=30d`
- **Backend**: `AnalyticsController.getDashboardMetrics(@RequestParam String period)`
- **Status**: ✅ Alinhado.

### 2. Pedidos (Admin)
- **Frontend**: `POST /admin/orders/${id}/refunds`
- **Backend**: `AdminOrderController.refund(@PathVariable UUID id)`
- **Status**: ✅ Alinhado.

### 3. Blog (Moderação)
- **Frontend**: `PATCH /admin/blog/comments/${id}/status`
- **Backend**: `AdminBlogController.updateCommentStatus(@PathVariable UUID id)`
- **Status**: ✅ Alinhado.

---

## ⚠️ Pontos de Atenção & Recomendações

1. **Uso de `/api` duplicado**: Certifique-se de que o `VITE_API_URL` não contenha `/api` no final se o axios já o adiciona, ou vice-versa. Atualmente o axios adiciona `/api` (linha 8 de `axios.ts`).
2. **UUID vs String**: O backend utiliza `UUID` para IDs. O frontend envia `string`. O Spring Boot faz a conversão automática, mas erros de formato (ex: ID inválido) resultarão em 400 Bad Request.
3. **Padrão de Resposta**: Muitos endpoints de listagem retornam `Page<T>` (Spring Data), que contém o array de dados na propriedade `content`. Os serviços frontend devem tratar isso (como visto em `OrderService.ts`).

> [!NOTE]
> Este mapeamento foi gerado com base na auditoria estática dos arquivos de serviço e controladores. Sempre consulte a documentação Swagger (`/swagger-ui.html`) do backend em execução para a lista de endpoints viva.

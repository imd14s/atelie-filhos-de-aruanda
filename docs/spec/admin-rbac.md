# 🛡️ Admin & RBAC - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Admin & RBAC** é responsável pela gestão de usuários administrativos, controle de acesso baseado em roles (RBAC), auditoria de ações, feature flags, cache, tenants, staff notifications e métricas consolidadas do sistema. Define a hierarquia de usuários e garante que apenas pessoas autorizadas tenham acesso a funcionalidades específicas.

### Problemas Resolvidos

- Falta de controle de acesso granular entre equipe administrativa
- Dificuldade em gerenciar permissões de funcionários (EMPLOYEE)
- Sem auditoria de ações administrativas
- Impossibilidade de ativar/desativar features sem deploy
- Dados temporários acumulados sem cleanup
- Múltiplos tenants sem gestão centralizada

### Objetivos

1. Definir roles hierárquicas (ADMIN, EMPLOYEE, CUSTOMER)
2. CRUD completo de usuários administrativos
3. Controlar acesso a endpoints por role via @PreAuthorize
4. Registrar auditoria de todas as ações administrativas
5. Gerenciar feature flags dinamicamente
6. Gerenciar cache do sistema
7. Gerenciar tenants (multitenancy)
8. Configurar notificações para equipe staff
9. Sumário consolidado do sistema

## Arquitetura / Fluxo

```mermaid
sequenceDiagram
    participant D as Dashboard Admin
    participant B as Backend API
    participant DB as Banco de Dados

    Note over D, B: Gestão de Usuários
    D->>B: POST /api/admin/users
    B->>DB: Cria usuário (EMPLOYEE)
    B-->>D: UserResponse

    D->>B: GET /api/admin/users
    B-->>D: Lista paginada com filtros

    D->>B: PUT /api/admin/users/{id}
    B->>DB: Atualiza dados do usuário
    B-->>D: UserResponse atualizado

    D->>B: DELETE /api/admin/users/{id}
    B->>DB: Soft delete (active=false)

    Note over D, B: Feature Flags
    D->>B: POST /api/admin/features
    B->>DB: Salva feature flag
    B-->>D: FeatureFlagResponse

    Note over D, B: Auditoria
    D->>B: GET /api/admin/audit-logs
    B->>DB: Busca logs paginados
    B-->>D: AuditLogPage

    Note over D, B: Cache
    D->>B: POST /api/admin/cache/refresh
    B->>DB: Limpa caches
    B-->>D: 200 OK

    Note over D, B: Tenants
    D->>B: GET /api/admin/tenants
    B-->>D: Lista de tenants

    Note over D, B: Staff Notifications
    D->>B: GET /api/admin/staff-notifications/users
    B-->>D: StaffUsers
    D->>B: PUT /api/admin/staff-notifications/configs
    B-->>D: Configs atualizadas
```

## Projetos Envolvidos

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | AdminUserService, AuditService, FeatureFlagService, CacheService, TenantService, StaffNotificationService |
| **dashboard (admin)** | CRUD de usuários, visualização de logs, gestão de flags/configs |

## APIs REST

### Admin Users (`/api/admin/users`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/users` | Listar usuários com filtros |
| POST | `/api/admin/users` | Criar usuário (EMPLOYEE) |
| PUT | `/api/admin/users/{id}` | Atualizar dados do usuário |
| DELETE | `/api/admin/users/{id}` | Remover usuário (soft delete) |

### Admin Orders (`/api/admin/orders`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/orders` | Listar todos os pedidos |
| POST | `/api/admin/orders/{id}/refunds` | Estornar pedido |
| POST | `/api/admin/orders/{id}/labels` | Gerar etiqueta de envio |

### Admin Payments (`/api/admin/payments`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/payments` | Listar transações |

### Admin Providers / Configs (`/api/admin/providers`, `/api/admin/provider-configs`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET/POST/PUT/DELETE | `/api/admin/providers` | CRUD de provedores |
| GET | `/api/admin/provider-configs` | Listar configs de provedores |

### Admin Reviews (`/api/admin/reviews`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/reviews` | Listar todas as avaliações |
| POST/PATCH/DELETE | `/api/admin/reviews/{id}/*` | Responder, moderar, remover |

### Admin Rules / Features (`/api/admin/rules`, `/api/admin/features`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/rules` | Listar regras de roteamento |
| GET/POST | `/api/admin/features` | Listar/criar feature flags |

### Admin Staff Notifications (`/api/admin/staff-notifications`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/staff-notifications/users` | Listar usuários staff |
| GET | `/api/admin/staff-notifications/configs` | Ver configs do usuário logado |
| PUT | `/api/admin/staff-notifications/configs` | Atualizar configs do usuário logado |

### Admin Subscriptions (`/api/admin/subscriptions`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/subscriptions/active` | Listar assinaturas ativas |

### Admin Audit Logs (`/api/admin/audit-logs`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/audit-logs` | Listar logs de auditoria (mais recentes primeiro) |

- Ordenação padrão: `timestamp DESC`, com desempate por `logId DESC` para manter a paginação estável.
- Filtros de query: `action`, `startDate`, `endDate`, `resource` (trecho do recurso, ex.: `FINANCE`, `PRODUCT`) e `performedBy` (e-mail/identificador do usuário).
- A ordenação é aplicada no backend; o painel não reordena a página no cliente.
- Paginação: `page` (0-based) e `size` (padrão 20). O painel usa `size=20` e carrega a próxima página na rolagem infinita.
- Os filtros são montados por `AuditLogSpecification` (Criteria API): só os filtros informados entram na consulta. Nunca usar JPQL com parâmetro opcional nulo (`:param IS NULL OR ... LOWER(CONCAT('%', :param, '%'))`): o PostgreSQL tipa o NULL como `bytea` e responde `function lower(bytea) does not exist` (500 em qualquer filtro). O H2 dos testes não reproduz isso — a cobertura fica em `AuditFilterPostgresIntegrationDDTTest` (Testcontainers/PostgreSQL).
- `action` inválida é ignorada (lista sem filtro de ação); `resource` e `performedBy` são parciais e sem diferenciar maiúsculas (`performedBy` casa nome **ou** e-mail).

### Admin Configs (`/api/admin/configs`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET/POST/DELETE | `/api/admin/configs` | CRUD de configurações do sistema |

### Admin Tenants (`/api/admin/tenants`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/tenants` | Listar tenants |

### Admin Summary / Dashboard (`/api/admin/summary`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/summary` | Resumo consolidado do sistema |

### Admin Media Operations (`/api/admin/media`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/admin/media/cleanup-orphans` | Limpar mídia órfã |

### Admin Cache (`/api/admin/cache`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/admin/cache/refresh` | Refrescar todos os caches |

### Admin Blog (`/api/admin/blog`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET/POST | `/api/admin/blog/categories` | CRUD categorias |
| PUT/DELETE | `/api/admin/blog/categories/{id}` | Atualizar/remover categoria |
| GET/POST | `/api/admin/blog/posts` | CRUD posts |
| PUT/DELETE | `/api/admin/blog/posts/{id}` | Atualizar/remover post |
| GET | `/api/admin/blog/comments` | Listar comentários |
| PATCH/DELETE | `/api/admin/blog/comments/{id}` | Moderar/remover comentário |
| POST | `/api/admin/blog/comments/{id}/replies` | Responder comentário |
| POST | `/api/admin/blog/ai/generate-content` | Gerar conteúdo com IA |
| POST | `/api/admin/blog/ai/generate-cover` | Gerar capa com IA |

### Admin Marketing Coupons (`/api/admin/marketing/coupons`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET/POST/PUT/PATCH/DELETE | `/api/admin/marketing/coupons` | CRUD de cupons promocionais |

### Admin Affiliates (`/api/admin/affiliates`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/affiliates` | Listar afiliados (com status filter) |
| GET | `/api/admin/affiliates/{id}` | Buscar afiliado por ID |
| POST | `/api/admin/affiliates` | Criar usuário + afiliado |
| PATCH | `/api/admin/affiliates/{id}` | Atualizar afiliado |
| POST | `/api/admin/affiliates/{id}/approve` | Aprovar afiliado |
| POST | `/api/admin/affiliates/{id}/reject` | Rejeitar afiliado |
| POST | `/api/admin/affiliates/{id}/suspend` | Suspender afiliado |
| POST | `/api/admin/affiliates/{id}/reinstate` | Reativar afiliado |
| PATCH | `/api/admin/affiliates/{id}/commission` | Atualizar taxa de comissão |
| PATCH | `/api/admin/affiliates/{id}/coupon` | Atualizar desconto do cupom |
| GET | `/api/admin/affiliates/{id}/commissions` | Extrato de comissões |
| POST | `/api/admin/affiliates/{id}/commissions/{commissionId}/pay` | Pagar comissão |
| POST | `/api/admin/affiliates/{id}/commissions/release` | Liberar comissões pendentes |
| GET | `/api/admin/affiliates/{id}/metrics` | Métricas do afiliado |
| GET | `/api/admin/affiliates/metrics` | Métricas consolidadas |

### Admin Dashboard (`/api/dashboard`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/dashboard/products` | Gestão de produtos no dashboard |
| GET | `/api/dashboard/summary` | Sumário público do dashboard |
| GET | `/api/dashboard/automation/status` | Status de automações |

## Matriz RBAC

| Endpoint | ADMIN | EMPLOYEE | CUSTOMER |
|----------|-------|----------|----------|
| `/api/admin/users/*` | ✅ | ❌ | ❌ |
| `/api/admin/orders/*` | ✅ | ❌ | ❌ |
| `/api/admin/payments/*` | ✅ | ❌ | ❌ |
| `/api/admin/providers/*` | ✅ | ❌ | ❌ |
| `/api/admin/provider-configs` | ✅ | ❌ | ❌ |
| `/api/admin/reviews/*` | ✅ | ❌ | ❌ |
| `/api/admin/rules` | ✅ | ❌ | ❌ |
| `/api/admin/features` | ✅ | ❌ | ❌ |
| `/api/admin/staff-notifications/*` | ✅ | ❌ | ❌ |
| `/api/admin/subscriptions/active` | ✅ | ❌ | ❌ |
| `/api/admin/audit-logs` | ✅ | ❌ | ❌ |
| `/api/admin/configs` | ✅ | ❌ | ❌ |
| `/api/admin/tenants` | ✅ | ❌ | ❌ |
| `/api/admin/summary` | ✅ | ❌ | ❌ |
| `/api/admin/media/cleanup-orphans` | ✅ | ❌ | ❌ |
| `/api/admin/cache/refresh` | ✅ | ❌ | ❌ |
| `/api/admin/blog/*` | ✅ | ❌ | ❌ |
| `/api/admin/affiliates/*` | ✅ | ❌ | ❌ |
| `/api/admin/marketing/coupons` | ✅ | ❌ | ❌ |
| `/api/admin/stock-alerts/*` | ✅ | ❌ | ❌ |
| `/api/admin/orders/{id}/refunds` | ✅ | ❌ | ❌ |
| `/api/admin/orders/{id}/labels` | ✅ | ❌ | ❌ |
| `/api/products` (POST/PUT/DELETE) | ✅ | ✅ | ❌ |
| `/api/products/{id}/variants` (POST/PATCH/DELETE) | ✅ | ✅ | ❌ |
| `/api/categories` (POST/PUT/DELETE) | ✅ | ✅ | ❌ |
| `/api/inventory/*` | ✅ | ❌ | ❌ |
| `/api/checkout` | ✅ | ✅ | ✅ |
| `/api/orders/me` | ❌ | ❌ | ✅ |
| `/api/customer/cards` | ❌ | ❌ | ✅ |
| `/api/subscriptions/my` | ❌ | ❌ | ✅ |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `AdminUserService` | CRUD de usuários administrativos |
| `AuditService` | Registro e consulta de logs de auditoria |
| `FeatureFlagService` | Gestão de feature flags |
| `CacheService` | Gestão de cache do sistema |
| `TenantService` | Gestão de tenants |
| `StaffNotificationService` | Configuração de notificações staff |
| `AdminDashboardService` | Métricas e resumos do admin |
| `AdminProviderService` | Gestão de provedores |
| `ChannelIntegrationService` | Integrações com canais externos |

## Regras de Negócio

### 1. Criação de Usuários

- Apenas ADMIN pode criar/alterar/remover usuários
- Senha deve ter mínimo 6 caracteres
- Email deve ser único
- Role inicial padrão: EMPLOYEE
- Suporta criação com dados completos (nome, email, role, avatar)

### 2. Atualização de Usuários

- ADMIN pode atualizar qualquer usuário, incluindo role
- EMPLOYEE não pode alterar própria role nem remover ADMIN
- Usuários podem editar próprios dados (exceto role)

### 3. Remoção de Usuários

- ADMIN não pode remover a si mesmo
- Remoção é soft delete (active = false)
- Histórico preservado para auditoria

### 4. Feature Flags

- Flags permitem feature releases graduais sem deploy
- Podem ser ativadas/desativadas via API ADMIN
- Suporta percentage rollout (futuro)
- Logs de mudança registrados em audit_logs

### 5. Auditoria

- A listagem segue ordem decrescente de `timestamp`; erros, avisos e ações recentes aparecem no topo.
- Filtros de `resource` e `performedBy` são combináveis com o intervalo de datas e mantêm a ordenação.
- Ações financeiras (vendas, despesas, origens, margem do site, insumos, fichas e estoque avulso) registram `resource = FINANCE` com o usuário autenticado.

| Campo | Descrição |
|-------|-----------|
| action | CREATE, UPDATE, DELETE, LOGIN |
| resource | Entidade afetada |
| resource_id | ID do recurso |
| performed_by | ID do usuário |
| timestamp | Data/hora |
| ip_address | IP do cliente |
| details | Dados adicionais (JSON) |

## Frontend Components

### Dashboard Admin

- **UserManagementPage**: CRUD de usuários, listagem, filtros
- **AuditLogPage**: Visualização de logs de auditoria em ordem decrescente, com filtros de ação, período, recurso e usuário; rolagem infinita de 20 em 20 (com botão "Carregar mais logs"); trocar qualquer filtro recomeça da primeira página e respostas de filtros antigos são descartadas; erro da API exibe aviso em vez de manter a lista anterior
- **FeatureFlagPage**: Gestão de feature flags
- **CacheSettings**: Controle de cache
- **TenantManagement**: Gestão de tenants
- **StaffNotificationConfig**: Configuração de notificações

## Security Considerations

- Endpoints ADMIN protegidos por `@PreAuthorize("hasRole('ADMIN')")`
- Auditoria obrigatória para todas ações destrutivas
- Soft delete com preservação de histórico
- Proteção contra enumeração de IDs
- Rate limiting em endpoints críticos

## Environment Variables

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `JWT_SECRET` | Secret JWT | Sim |
| `DEFAULT_ADMIN_EMAIL` | Email admin inicial | Não |
| `DEFAULT_ADMIN_PASSWORD` | Senha admin inicial | Não |
| `CACHE_TTL_MINUTES` | TTL do cache (minutos) | Não |

---

## Bloco para MASTER_INDEX.md

```markdown
### 🛡️ Admin & RBAC
- **Arquivo:** `docs/spec/admin-rbac.md`
- **Domínio:** Admin / Security
- **Descrição:** Gestão de usuários administrativos, RBAC, feature flags, auditoria, cache, tenants e staff notifications
```

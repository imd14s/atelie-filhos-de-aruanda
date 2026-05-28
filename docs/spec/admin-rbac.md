# 🛡️ Admin & RBAC - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Admin & RBAC** é responsável pela gestão de usuários administrativos, controle de acesso baseado em roles (RBAC), e permissões granulares. Define hierarquia de usuários e garante que apenas pessoas autorizadas tenham acesso a funcionalidades administrativas.

### Problema Resolvido

- Falta de controle de acesso granular
- Dificuldade em gerenciar equipe
- Sem auditoria de ações administrativas
- Não era possível delegar permissões específicas

### Objetivos

1. Definir roles hierárquicas (ADMIN, EMPLOYEE, CUSTOMER)
2. Criar/atualizar/remover usuários administrativos
3. Controlar acesso a endpoints por role
4. Registrar auditoria de todas as ações
5. Configurar permissões de equipe

## Roles e Permissões

```
ADMIN
├── EMPLOYEE
│   └── CUSTOMER
```

| Role | Permissões |
|------|------------|
| ADMIN | Acesso total: usuários, configurações, relatórios, pedidos, produtos |
| EMPLOYEE | Gestão de pedidos, produtos, categorias (sem usuários) |
| CUSTOMER | Acesso à loja (compras, perfil, pedidos próprios) |

## Fluxo de Integração

```mermaid
sequenceDiagram
    participant A as Admin Dashboard
    participant B as Backend API
    participant DB as Banco de Dados

    Note over A, B: Fluxo 1: Gestão de Usuários
    A->>B: POST /api/admin/users
    B->>DB: Cria usuário (EMPLOYEE)
    B-->>A: UserResponse

    A->>B: GET /api/admin/users
    B-->>A: Lista paginada

    A->>B: PUT /api/admin/users/{id}
    B->>DB: Atualiza dados
    B-->>A: UserResponse (atualizado)

    Note over A, B: Fluxo 2: Controle de Acesso
    A->>B: GET /api/admin/roles
    B-->>A: Lista de roles disponíveis

    Note over B, DB: Fluxo 3: Auditoria
    B->>DB: Registra ação em audit_logs
    B->>DB: Registra IP, user_id, timestamp
```

## APIs REST

### Admin Users (`/api/admin/users`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/users` | Listar usuários (com filtros) |
| POST | `/api/admin/users` | Criar usuário employee |
| PUT | `/api/admin/users/{id}` | Atualizar usuário |
| DELETE | `/api/admin/users/{id}` | Remover usuário |

### Admin General (`/api/admin`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/dashboard` | Métricas gerais |
| GET | `/api/admin/summary` | Resumo do sistema |

### Admin Orders (`/api/admin/orders`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/orders` | Listar todos os pedidos |
| PATCH | `/api/admin/orders/{id}` | Atualizar pedido |
| POST | `/api/admin/orders/{id}/refund` | Estornar pedido |

### Admin Config (`/api/admin/config`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/config` | Listar configurações |
| PUT | `/api/admin/config` | Atualizar configurações |

### Feature Flags (`/api/admin/feature-flags`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/feature-flags` | Listar feature flags |
| PUT | `/api/admin/feature-flags/{name}` | Ativar/desativar feature |

### Audit Logs (`/api/admin/audit`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/audit` | Listar logs de auditoria |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `AdminUserService` | Criação, atualização, listagem de usuários |
| `AdminDashboardService` | Métricas e resumos do admin |
| `FeatureFlagService` | Gestão de feature flags |
| `AuditService` | Registro de auditoria |

## Regras de Negócio

### 1. Criação de Usuários

- Apenas ADMIN pode criar usuários
- Senha deve ter mínimo 6 caracteres
- Email deve ser único
- Role inicial padrão: EMPLOYEE

### 2. Atualização de Usuários

- ADMIN pode atualizar qualquer usuário
- EMPLOYEE não pode alterar role ou remover ADMIN
- Usuários podem editar próprios dados (exceto role)

### 3. Remoção de Usuários

- ADMIN não pode remover a si mesmo
- Remoção é "soft delete" (active = false)
- Histórico preservado para auditoria

### 4. Feature Flags

- Flags permitem feature releases graduais
- Podem ser ativadas/desativadas sem deploy
- Suporta percentage rollout (futuro)

## Auditoria

### Campos Registrados

| Campo | Descrição |
|-------|-----------|
| action | CREATE, UPDATE, DELETE, LOGIN |
| resource | Entidade afetada |
| resource_id | ID do recurso |
| performed_by | ID do usuário |
| timestamp | Data/hora |
| ip_address | IP do cliente |
| details | Dados adicionais (JSON) |

## Variáveis de Ambiente

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `JWT_SECRET` | Secret JWT | Sim |
| `DEFAULT_ADMIN_EMAIL` | Email admin inicial | Não |
| `DEFAULT_ADMIN_PASSWORD` | Senha admin inicial | Não |

## Testes DDT

### Cenários de Sucesso
- [CF] ADMIN cria employee
- [CF] ADMIN lista usuários
- [CF] ADMIN atualiza usuário
- [CF] ADMIN remove usuário

### Cenários de Falha
- [SA] EMPLOYEE tenta criar usuário → 403
- [SA] EMPLOYEE tenta listar usuários → 403
- [SA] Usuário tenta acessar endpoint admin → 403
- [FE] Email duplicado → 400

---

## Bloco para MASTER_INDEX.md

```markdown
### 🛡️ Admin & RBAC
- **Arquivo:** `docs/spec/admin-rbac.md`
- **Domínio:** Admin / Security
- **Descrição:** Gestão de usuários administrativos, RBAC, feature flags e auditoria
```

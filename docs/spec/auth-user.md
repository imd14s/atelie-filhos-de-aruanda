# 🔐 Authentication & User Management - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Authentication & User Management** gerencia o ciclo de vida completo de identidade digital: registro, verificação de email, login (email/senha e Google OAuth), refresh de tokens, recuperação de senha, gestão de perfil, endereços, cartões salvos, favoritos e histórico de navegação. Suporta dois ambientes distintos (store e dashboard) com cookies HttpOnly segregados e roles hierárquicas.

### Problemas Resolvidos

- Registro e autenticação inseguros sem validação de email
- Dificuldade em gerenciar sessões entre store e dashboard
- Falta de suporte a OAuth social (Google)
- Recuperação de senha manual e insegura
- Usuário sem centralização de dados (perfil, endereços, cartões)
- Histórico e favoritos não persistidos entre sessões
- Sem diferenciação de roles para acesso administrativo

### Objetivos

1. Registro com verificação de email (código de 6 dígitos)
2. Login seguro com cookies HttpOnly segregados por app
3. Google OAuth v2 com fluxo popup
4. Refresh automático de tokens com renovação silenciosa
5. Recuperação de senha por email
6. CRUD de perfil, endereços, cartões salvos
7. Favoritos e histórico de navegação persistidos
8. Roles hierárquicas (ADMIN, EMPLOYEE, CUSTOMER, AFFILIATE)

## Arquitetura / Fluxo

```mermaid
sequenceDiagram
    participant S as Store Frontend
    participant D as Dashboard Admin
    participant B as Backend API
    participant G as Google OAuth
    participant DB as Banco de Dados
    participant E as Email Service

    Note over S, B: Fluxo 1: Registro
    S->>B: POST /api/auth/register (X-App-ID: store)
    B->>DB: Cria usuário (INACTIVE)
    B->>E: Envia código de verificação (6 dígitos)
    B-->>S: 201 Created

    S->>B: POST /api/auth/verify (email, code)
    B->>DB: Ativa usuário
    B-->>S: LoginResponse

    Note over S, B: Fluxo 2: Login Store
    S->>B: POST /api/auth/login (X-App-ID: store)
    B->>DB: Valida credenciais
    B-->>S: Set-Cookie: auth_token (15min), refresh_token (30d)

    Note over D, B: Fluxo 3: Login Dashboard
    D->>B: POST /api/auth/login (X-App-ID: dashboard)
    B-->>D: Set-Cookie: auth_token_admin (15min), refresh_token_admin (30d)

    Note over S, G: Fluxo 4: Google OAuth
    S->>G: Popup login
    G-->>S: Credential token
    S->>B: POST /api/auth/sessions/google (X-App-ID: store)
    B->>G: Valida token
    B->>DB: Cria/retorna usuário
    B-->>S: Set-Cookie + LoginResponse

    Note over S, B: Fluxo 5: Auto-Refresh
    S->>B: POST /api/auth/refresh
    B-->>S: Set-Cookie: novos tokens

    Note over S, B: Fluxo 6: Password Reset
    S->>B: POST /api/auth/password-reset/requests
    B->>E: Envia link de reset
    S->>B: POST /api/auth/password-reset/confirm
    B->>DB: Atualiza senha

    Note over S, B: Fluxo 7: Perfil do Usuário
    S->>B: GET /users/profile
    B-->>S: UserProfileDTO
    S->>B: PUT /users/profile
    B->>DB: Atualiza perfil

    Note over S, B: Fluxo 8: Endereços
    S->>B: GET /api/addresses
    B-->>S: Lista de endereços
    S->>B: POST /api/addresses
    B->>DB: Novo endereço
```

## Projetos Envolvidos

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | AuthService, UserService, AddressService, CustomerCardService, FavoriteService, HistoryService, TokenService, GoogleOAuthService |
| **store (frontend)** | AuthModal, PasswordResetPage, ProfilePage, AddressesPage, SavedCardsPage, FavoritesPage |
| **dashboard (admin)** | LoginPage (admin auth), UserManagement via AdminUserService |

## APIs REST

### Auth Flow (`/api/auth`) - Público (exceto me/refresh)

| Método | Endpoint | Descrição | Acesso |
|--------|----------|-----------|--------|
| POST | `/api/auth/register` | Registrar novo usuário | Público |
| POST | `/api/auth/verify` | Verificar email com código | Público |
| POST | `/api/auth/validate-code` | Validar código de verificação | Público |
| POST | `/api/auth/verification-codes/resend` | Reenviar código de verificação | Público |
| POST | `/api/auth/login` | Login (email + senha) | Público |
| POST | `/api/auth/sessions/google` | Login via Google OAuth | Público |
| POST | `/api/auth/refresh` | Renovar tokens | Authenticated |
| POST | `/api/auth/logout` | Logout (limpar cookies) | Authenticated |
| GET | `/api/auth/me` | Usuário atual (LoginResponse) | Authenticated |
| POST | `/api/auth/password-reset/requests` | Solicitar reset de senha | Público |
| POST | `/api/auth/password-reset/confirm` | Confirmar reset de senha | Público |

### Headers Específicos

| Header | Valor | Uso |
|--------|-------|-----|
| `X-App-ID` | `store` ou `dashboard` | Diferencia ambiente de autenticação |
| `Cookie` | `auth_token` / `refresh_token` | Store session |
| `Cookie` | `auth_token_admin` / `refresh_token_admin` | Dashboard session |

### User Profile (`/users/profile`) - Authenticated

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/users/profile` | Obter perfil do usuário logado |
| PUT | `/users/profile` | Atualizar perfil |

### Addresses (`/api/addresses`) - Authenticated

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/addresses` | Listar endereços do usuário |
| POST | `/api/addresses` | Criar novo endereço |
| PUT | `/api/addresses/{id}` | Atualizar endereço |
| DELETE | `/api/addresses/{id}` | Remover endereço |
| POST | `/api/addresses/validate` | Validar CEP/endereço |

### Customer Cards (`/api/customer/cards`) - CUSTOMER

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/customer/cards` | Listar cartões salvos |
| POST | `/api/customer/cards` | Salvar novo cartão (tokenizado) |
| DELETE | `/api/customer/cards/{id}` | Remover cartão salvo |

### Orders (`/api/orders/me`) - Authenticated

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/orders/me` | Histórico de pedidos do usuário |

### Favorites (`/api/favorites`) - Authenticated

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/favorites` | Listar favoritos |
| POST | `/api/favorites` | Adicionar aos favoritos |
| DELETE | `/api/favorites/{productId}` | Remover dos favoritos |

### History (`/api/history/my`) - Authenticated

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/history/my` | Histórico de navegação/produtos |
| POST | `/api/history/my` | Adicionar ao histórico |
| DELETE | `/api/history/my` | Limpar histórico |

## Cookies

| Cookie | App | TTL | Descrição |
|--------|-----|-----|-----------|
| `auth_token` | Store | 15 min | Access token JWT |
| `refresh_token` | Store | 30 days | Refresh token JWT |
| `auth_token_admin` | Dashboard | 15 min | Access token JWT |
| `refresh_token_admin` | Dashboard | 30 days | Refresh token JWT |

## Matriz RBAC

| Role | Descrição |
|------|-----------|
| `ADMIN` | Acesso total ao sistema |
| `EMPLOYEE` | Acesso a produtos, categorias, pedidos (não admin) |
| `CUSTOMER` | Acesso à loja, compras, perfil |
| `AFFILIATE` | Customer + dashboard de afiliado |

| Endpoint | ADMIN | EMPLOYEE | CUSTOMER |
|----------|-------|----------|----------|
| `/api/auth/*` | ✅ | ✅ | ✅ |
| `/api/addresses/*` | ✅ | ✅ | ✅ |
| `/api/customer/cards/*` | ❌ | ❌ | ✅ |
| `/api/orders/me` | ❌ | ❌ | ✅ |
| `/api/favorites/*` | ❌ | ❌ | ✅ |
| `/api/history/my` | ❌ | ❌ | ✅ |
| `/users/profile` | ✅ | ✅ | ✅ |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `AuthService` | Registro, login, refresh, logout, Google OAuth |
| `VerificationCodeService` | Geração e validação de códigos de email |
| `PasswordResetService` | Fluxo de reset de senha (request + confirm) |
| `TokenService` | Geração, validação e refresh de JWT |
| `GoogleOAuthService` | Validação de credential token Google |
| `UserService` | CRUD de perfil de usuário |
| `AddressService` | CRUD de endereços do usuário |
| `CustomerCardService` | Gestão de cartões salvos (Mercado Pago) |
| `FavoriteService` | Gestão de favoritos |
| `HistoryService` | Histórico de navegação/produtos |

## Regras de Negócio

### 1. Registro e Verificação

1. Email deve ser único no sistema
2. Senha mínima de 6 caracteres
3. Código de verificação: 6 dígitos, expira em 15 min
4. Usuário criado como INACTIVE até verificar email
5. Reenvio de código permitido a cada 60 segundos
6. Máximo de 3 tentativas de código inválido antes de bloquear

### 2. Autenticação

1. Store usa cookies `auth_token` + `refresh_token`
2. Dashboard usa cookies `auth_token_admin` + `refresh_token_admin`
3. X-App-ID header obrigatório em login
4. Auth flow (endpoints de login/register/verify/google/refresh/logout) excluídos de auto-refresh 401
5. `/api/auth/me` permite auto-refresh (não está no auth-flow)
6. Refresh token rotacionado a cada uso (token reuse detection)

### 3. Google OAuth

1. Fluxo popup (não redirect) via @react-oauth/google
2. Google credential token validado no backend
3. Se email já existe, vincula conta Google
4. Se não existe, cria nova conta
5. Documentação refere branch `aruanda_versão_0.2` como versão estável

### 4. Roles

1. Role armazenada como string em `users.role`
2. ADMIN pode criar EMPLOYEE
3. Role pode ser alterada apenas por ADMIN
4. AFFILIATE é extensão de CUSTOMER

### 5. Perfil do Usuário

1. GET /users/profile retorna dados via authService.fetchMe
2. PUT permite atualizar nome, telefone, avatar
3. Email não pode ser alterado pelo usuário

### 6. Endereços

1. Usuário pode ter múltiplos endereços
2. Endereço pode ser marcado como principal
3. CEP validado via POST /api/addresses/validate
4. Endereços deletados são soft delete

### 7. Cartões Salvos

1. Cartões tokenizados via Mercado Pago (nunca armazenados raw)
2. Associados ao customer_id do Mercado Pago
3. Apenas role CUSTOMER pode gerenciar

## Frontend Components

### Store (Frontend)

- **AuthModal**: Modal de login/registro (email/password + Google OAuth)
- **PasswordResetPage**: Formulário de solicitação e confirmação de reset
- **ProfilePage**: Visualização e edição de perfil (via authService.fetchMe)
- **AddressesPage**: CRUD de endereços
- **SavedCardsPage**: Listagem e remoção de cartões salvos
- **FavoritesPage**: Listagem de produtos favoritos
- **authService**: login, register, verify, validateCode, resendCode, googleLogin, refresh, logout, fetchMe
- **addressService**: list, create, update, delete, validate
- **cardService**: list, save, delete

### Dashboard Admin

- **LoginPage**: Login administrativo com X-App-ID: dashboard

## Security Considerations

- Cookies configurados como HttpOnly, Secure, SameSite=Strict
- Refresh token rotation com detecção de reuse
- Rate limiting em endpoints de login (5 tentativas/minuto)
- Código de verificação com expiração e limite de tentativas
- Google credential token validado no backend (não confiar apenas no client)
- Proteção contra timing attack em comparação de senhas
- Tokens JWT com claims: sub, role, app (store/dashboard)
- Password reset tokens com expiração (1h) e uso único

## Environment Variables

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `JWT_SECRET` | Secret para assinatura JWT | Sim |
| `JWT_ACCESS_EXPIRATION` | TTL access token (ex: 15m) | Não |
| `JWT_REFRESH_EXPIRATION` | TTL refresh token (ex: 30d) | Não |
| `GOOGLE_CLIENT_ID` | Client ID do Google OAuth | Sim |
| `VERIFICATION_CODE_EXPIRATION` | TTL código verificação | Não |
| `PASSWORD_RESET_TOKEN_EXPIRATION` | TTL token reset senha | Não |

## Test DDT Scenarios

| Cenário | Pré-condição | Ação | Resultado Esperado |
|---------|-------------|------|-------------------|
| Registro com sucesso | Email não cadastrado | POST /api/auth/register | 201 + email enviado |
| Registro com email duplicado | Email já existe | POST /api/auth/register | 409 Conflict |
| Login store válido | Usuário ativo | POST /api/auth/login (X-App-ID: store) | 200 + Set-Cookie auth_token + refresh_token |
| Login dashboard válido | Usuário ADMIN ativo | POST /api/auth/login (X-App-ID: dashboard) | 200 + Set-Cookie auth_token_admin |
| Google OAuth sucesso | Token Google válido | POST /api/auth/sessions/google | 200 + cookies |
| Refresh token expirado | Refresh expirado | POST /api/auth/refresh | 401 Unauthorized |
| Verificação código inválido | Código errado | POST /api/auth/verify | 400 Bad Request |
| Acesso sem auth | Sem cookie | GET /api/addresses | 401 Unauthorized |
| Favoritos sem role CUSTOMER | Role EMPLOYEE | POST /api/favorites | 403 Forbidden |
| Password reset completo | Email existe | request + confirm | 200 + senha alterada |

---

## Bloco para MASTER_INDEX.md

```markdown
### 🔐 Authentication & User Management
- **Arquivo:** `docs/spec/auth-user.md`
- **Domínio:** Identity / Security
- **Descrição:** Registro, verificação de email, login (email + Google OAuth), refresh, logout, perfil, endereços, cartões salvos, favoritos e histórico
```

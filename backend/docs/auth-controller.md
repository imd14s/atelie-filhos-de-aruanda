# Especificação: AuthController (API de Autenticação)

## 1. Objetivo
Controlador REST para gestão de autenticação e registro de usuários. Implementa endpoints para login, registro, verificação de conta, OAuth Google e logout.

## 2. Localização no Projeto
```
backend/src/main/java/com/atelie/ecommerce/
├── api/auth/
│   ├── AuthController.java
│   ├── dto/
│   │   ├── LoginRequest.java
│   │   ├── LoginResponse.java
│   │   ├── RegisterRequest.java
│   │   ├── GoogleLoginRequest.java
│   │   ├── VerifyRequest.java
│   │   └── VerificationResponse.java
│   └── util/
│       └── AuthCookieHelper.java
└── application/service/auth/
    └── AuthService.java
```

## 3. Tecnologias e Plugins
- **Framework:** Spring Boot 3.x
- **Segurança:** Spring Security + JWT
- **Validação:** Jakarta Validation
- ** Cookies:** HttpOnly cookies para token JWT
- **OAuth:** Google OAuth 2.0

## 4. Dependências Relacionadas
- `AuthService` (Serviço de autenticação)
- `AuthCookieHelper` (Gerenciamento de cookies)
- `UserPrincipal` (Representação do usuário autenticado)
- `Role` (Enum de roles)
- `LoginRequest`, `RegisterRequest`, `GoogleLoginRequest` (DTOs)

## 5. Contrato de Interface (API)

### Endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| POST | `/api/auth/register` | Registra novo cliente |
| POST | `/api/auth/verify` | Verifica código de confirmação |
| POST | `/api/auth/verification-codes/resend` | Reenvia código de verificação |
| POST | `/api/auth/sessions/google` | Login via Google OAuth |
| POST | `/api/auth/login` | Login com email/senha |
| POST | `/api/auth/logout` | Logout (limpa cookie) |
| GET | `/api/auth/me` | Retorna perfil do usuário autenticado |

---

### POST /api/auth/register

**Descrição:** Registra novo cliente no sistema.

**Parâmetros de Entrada:**
- Body (JSON):
```json
{
  "email": "usuario@email.com",
  "password": "senha123",
  "name": "João Silva",
  "cellphone": "11999999999",
  "birthDate": "1990-01-15",
  "gender": "MASCULINO"
}
```

**Headers:**
- `Content-Type: application/json`

**Respostas:**
- `201 Created` - Registro realizado com sucesso
- `400 Bad Request` - Dados inválidos ou email já existente
- `422 Unprocessable Entity` - Email já cadastrado

---

### POST /api/auth/verify

**Descrição:** Verifica código de confirmação de email.

**Parâmetros de Entrada:**
- Body (JSON):
```json
{
  "email": "usuario@email.com",
  "code": "123456"
}
```

**Respostas:**
- `200 OK` - Verificação bem-sucedida
```json
{
  "message": "Conta verificada com sucesso"
}
```
- `400 Bad Request` - Código inválido
- `422 Unprocessable Entity` - Código expirado

---

### POST /api/auth/sessions/google

**Descrição:** Login/register via Google OAuth.

**Parâmetros de Entrada:**
- Headers:
  - `X-App-ID: store` (ou `admin`)
- Body (JSON):
```json
{
  "email": "usuario@gmail.com",
  "name": "João Silva",
  "picture": "https://lh3.googleusercontent.com/...",
  "googleId": "google-123456789"
}
```

**Respostas:**
- `200 OK` - Login realizado
```json
{
  "token": "eyJhbGciOiJIUzI1NiIs...",
  "userId": "uuid-a1b2c3d4",
  "email": "usuario@gmail.com",
  "name": "João Silva",
  "role": "CUSTOMER"
}
```
- `404 Not Found` - Endpoint não configurado
- `422 Unprocessable Entity` - Dados OAuth inválidos

---

### POST /api/auth/login

**Descrição:** Login com email e senha.

**Parâmetros de Entrada:**
- Headers:
  - `X-App-ID: store` (ou `admin`)
- Body (JSON):
```json
{
  "email": "usuario@email.com",
  "password": "senha123"
}
```

**Respostas:**
- `200 OK` - Login bem-sucedido
```json
{
  "token": "eyJhbGciOiJIUzI1NiIs...",
  "userId": "uuid-a1b2c3d4",
  "email": "usuario@email.com",
  "name": "João Silva",
  "role": "CUSTOMER"
}
```
- `401 Unauthorized` - Credenciais inválidas
- `403 Forbidden` - Conta não verificada

---

### POST /api/auth/logout

**Descrição:** Logout - limpa cookie de autenticação.

**Parâmetros de Entrada:**
- Headers:
  - `X-App-ID: store` (ou `admin`)

**Respostas:**
- `200 OK` - Logout realizado

---

### GET /api/auth/me

**Descrição:** Retorna dados do usuário autenticado.

**Parâmetros de Entrada:**
- Headers:
  - `Authorization: Bearer <token>`
  - `X-App-ID: store`

**Respostas:**
- `200 OK` - Dados do usuário
```json
{
  "token": "eyJhbGciOiJIUzI1NiIs...",
  "userId": "uuid-a1b2c3d4",
  "email": "usuario@email.com",
  "name": "João Silva",
  "role": "CUSTOMER"
}
```
- `401 Unauthorized` - Token inválido ou expirado

## 6. Regras de Segurança

| Regra | Descrição |
|-------|-----------|
| **JWT** | Token Bearer em cookie HttpOnly |
| **X-App-ID** | Header para ambiente (store/admin) |
| **Roles** | CUSTOMER, ADMIN, EMPLOYEE |
| **Senha** | BCrypt hash |
| **Google OAuth** | Validação via Google API |

## 7. Testes e Garantia de Qualidade

### Testes Unitários
- **Cenário:** Registro com email duplicado
  - Given: RegisterRequest com email existente
  - When: POST /api/auth/register
  - Then: Retorna 400 ou 422

- **Cenário:** Login com senha incorreta
  - Given: LoginRequest com senha errada
  - When: POST /api/auth/login
  - Then: Retorna 401

- **Cenário:** Access to admin endpoint com role CUSTOMER
  - Given: Token com role CUSTOMER
  - When: GET /api/admin/...
  - Then: Retorna 403 Forbidden

### Testes de Integração
- `AuthControllerIntegrationTest` - Validação de endpoints
- `googleLogin_DDT` - Data-driven test para OAuth
- `verify_DDT` - Data-driven test para verificação

## 8. Credenciais e Variáveis de Ambiente

### Variáveis de Ambiente (JWT)
```env
# JWT Configuration (Spring: app.security.jwt.*)
app.security.jwt.secret=${JWT_SECRET:***REMOVED***}
app.security.jwt.expiration-ms=${JWT_EXPIRATION_MS:86400000}
app.security.jwt.roles-claim=${JWT_ROLES_CLAIM:roles}
```

> **Nota:** As variáveis reais usam o prefixo `app.security.jwt.secret`, não `JWT_SECRET`.

### Google OAuth - ✅ SEGURANÇA IMPLEMENTADA

**STATUS ATUAL:** A vulnerabilidade crítica foi **corrigida**. O backend agora valida o `idToken` com a Google API antes de confiar nos dados.

**Fluxo Seguro (Implementado):**
1. Frontend → Google OAuth (no navegador) → Recebe `idToken`
2. Frontend → Backend `{ idToken: "Google JWT" }`
3. Backend → Google API (valida token via `GoogleIdTokenVerifier`)
4. Backend → Extrai dados do payload validado (`GoogleUserInfo`)
5. Backend → Cria/atualiza usuário com dados validados

**Implementação (AuthService.java):**
```java
public LoginResponse googleLogin(String idTokenString, String appId) {
    // 1. Validar token com Google API
    GoogleUserInfo googleUser = googleAuthService.validateIdToken(idTokenString);
    
    // 2. Extrair dados do payload validado
    String email = googleUser.email();
    String googleId = googleUser.googleId();
    
    // 3. Criar/atualizar usuário com dados validados
}
```

**Componentes Criados:**
- `GoogleAuthService` — Valida `idToken` usando `GoogleIdTokenVerifier` (Google API Client)
- `GoogleUserInfo` — Record com dados extraídos do payload validado
- Configuração: `app.security.google.client-id` via `GOOGLE_CLIENT_ID` env var

**Dependência Adicionada:**
```xml
<dependency>
  <groupId>com.google.api-client</groupId>
  <artifactId>google-api-client</artifactId>
  <version>2.2.0</version>
</dependency>
```

**Status:** 🟢 **RESOLVIDO** — Validação backend implementada.

### Credenciais no Banco de Dados (Tabela `users`)

| Coluna | Tipo | Descrição | Segurança |
|--------|------|-----------|-----------|
| `password` | VARCHAR(255) | Hash BCrypt | ✅ Criptografado |
| `google_id` | VARCHAR(255) | ID Google vinculado | ⚠️ Texto plano |
| `verification_token` | VARCHAR(255) | Token verificação email | ⚠️ Texto plano |
| `reset_password_token` | VARCHAR(255) | Token reset senha | ⚠️ Texto plano |
| `reset_password_expires_at` | TIMESTAMP | Expiração token | - |

---

## Bloco para MASTER_INDEX.md

```markdown
### 🔐 Auth Controller (Autenticação)
- **Arquivo:** `spec/backend/auth-controller.md`
- **Domínio:** Auth
- **Descrição:** API REST para autenticação, registro e OAuth Google
```
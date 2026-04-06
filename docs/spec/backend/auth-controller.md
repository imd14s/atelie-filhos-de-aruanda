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
| **X-App-ID** | Header para区分 ambiente (store/admin) |
| **Roles** | CUSTOMER, ADMIN, STAFF |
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
```env
# JWT
JWT_SECRET=your_jwt_secret_key_min_256_chars
JWT_EXPIRATION=86400000

# Google OAuth
GOOGLE_CLIENT_ID=client-id-google
GOOGLE_CLIENT_SECRET=client-secret-google
GOOGLE_REDIRECT_URI=https://seudominio.com/oauth/callback
```

---

## Bloco para MASTER_INDEX.md

```markdown
### 🔐 Auth Controller (Autenticação)
- **Arquivo:** `spec/backend/auth-controller.md`
- **Domínio:** Auth
- **Descrição:** API REST para autenticação, registro e OAuth Google
```
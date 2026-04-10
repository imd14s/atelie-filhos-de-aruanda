# Especificação: UserAddressController (API de Endereços)

## 1. Objetivo
Controlador REST para gestão de endereços de entrega do usuário autenticado. Permite criar, listar, atualizar e excluir endereços.

## 2. Localização no Projeto
```
backend/src/main/java/com/atelie/ecommerce/
├── api/customer/
│   ├── UserAddressController.java
│   ├── dto/
│   │   ├── UserAddressRequest.java
│   │   └── UserAddressResponse.java
│   └── mapper/
│       └── UserAddressMapper.java
├── domain/customer/model/
│   └── UserAddress.java
└── application/service/customer/
    └── UserAddressService.java
```

## 3. Tecnologias e Plugins
- **Framework:** Spring Boot 3.x
- **Validação:** Jakarta Validation
- **Segurança:** Spring Security + PreAuthorize
- **Mapeamento:** MapStruct (UserAddressMapper)

## 4. Dependências Relacionadas
- `UserAddressService` (Serviço de endereços)
- `UserAddressMapper` (Conversão DTO ↔ Domain)
- `UserPrincipal` (Usuário autenticado)
- `UserAddress` (Modelo de domínio)

## 5. Contrato de Interface (API)

### Endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| GET | `/api/addresses` | Lista todos os endereços do usuário |
| POST | `/api/addresses` | Cria novo endereço |
| PUT | `/api/addresses/{addressId}` | Atualiza endereço existente |
| DELETE | `/api/addresses/{addressId}` | Remove endereço |

**Headers obrigatórios:**
- `Authorization: Bearer <token JWT>`
- `Content-Type: application/json` (para POST/PUT)

---

### GET /api/addresses

**Descrição:** Lista todos os endereços do usuário autenticado.

**Respostas:**
- `200 OK` - Lista de endereços
```json
[
  {
    "id": "uuid-a1b2c3d4",
    "label": "Casa",
    "street": "Rua Principal",
    "number": "123",
    "complement": "Apto 1",
    "neighborhood": "Centro",
    "city": "São Paulo",
    "state": "SP",
    "zipCode": "01234-567",
    "isDefault": true
  }
]
```
- `401 Unauthorized` - Token não fornecido ou inválido

---

### POST /api/addresses

**Descrição:** Cria novo endereço para o usuário.

**Corpo da Requisição (UserAddressRequest):**
```json
{
  "label": "Casa",
  "street": "Rua das Flores",
  "number": "456",
  "complement": "Bloco B",
  "neighborhood": "Jardim América",
  "city": "Rio de Janeiro",
  "state": "RJ",
  "zipCode": "22000-000",
  "isDefault": false
}
```

**Respostas:**
- `201 Created` - Endereço criado
```json
{
  "id": "uuid-a1b2c3d4",
  "label": "Casa",
  "street": "Rua das Flores",
  "number": "456",
  "complement": "Bloco B",
  "neighborhood": "Jardim América",
  "city": "Rio de Janeiro",
  "state": "RJ",
  "zipCode": "22000-000",
  "isDefault": false
}
```
- `400 Bad Request` - Dados inválidos (CEP, estado, etc.)
- `401 Unauthorized` - Token não fornecido
- `500 Internal Server Error` - Erro interno (ex: NPE se principal nulo)

---

### PUT /api/addresses/{addressId}

**Descrição:** Atualiza endereço existente.

**Parâmetros de Path:**
- `addressId` - UUID do endereço

**Corpo da Requisição:** Mesmo que POST

**Respostas:**
- `200 OK` - Endereço atualizado
- `400 Bad Request` - Dados inválidos
- `401 Unauthorized` - Token não fornecido
- `403 Forbidden` - Acesso negado (endereço pertence a outro usuário)
- `404 Not Found` - Endereço não encontrado

---

### DELETE /api/addresses/{addressId}

**Descrição:** Remove endereço do usuário.

**Parâmetros de Path:**
- `addressId` - UUID do endereço

**Respostas:**
- `204 No Content` - Endereço removido
- `401 Unauthorized` - Token não fornecido
- `403 Forbidden` - Acesso negado

## 6. Regras de Segurança

| Regra | Descrição |
|-------|-----------|
| `@PreAuthorize("isAuthenticated()")` | Exige autenticação |
| `@AuthenticationPrincipal UserPrincipal` | Extrai ID do usuário do token |
| **IDOR Protection** | Valida que endereço pertence ao usuário |
| **CEP Validation** | Validação de formato de CEP |

## 7. Testes e Garantia de Qualidade

### Testes de Integração
- `UserAddressControllerIntegrationTest` - Validação de endpoints

**Cenários testados:**
- `listAddresses_ShouldReturn200` - Listar endereços autenticado
- `createAddress_Scenarios[1]` - Criar endereço válido → 201
- `createAddress_Scenarios[2]` - CEP inválido → 400
- `updateAddress_Scenarios[1]` - Atualizar endereço existente → 200
- `updateAddress_Scenarios[2]` - IDOR (endereço de outro) → 403

### Problemas Conhecidos (Auditoria)
- **Falha:** NPE em `principal.getId()` quando principal é nulo
- **Correção:** Adicionar `.with(user(createMockUser()))` nos testes

## 8. Modelo de Dados

### UserAddress (Domain Model)
| Campo | Tipo | Descrição |
|-------|------|-----------|
| id | UUID | Identificador único |
| userId | UUID | ID do usuário dono |
| label | String | Label (Casa, Trabalho) |
| street | String | Nome da rua |
| number | String | Número |
| complement | String | Complemento |
| neighborhood | String | Bairro |
| city | String | Cidade |
| state | String | Estado (UF) |
| zipCode | String | CEP |
| isDefault | Boolean | Endereço padrão |

---

## Bloco para MASTER_INDEX.md

```markdown
### 📍 User Address Controller (Endereços)
- **Arquivo:** `spec/backend/user-address-controller.md`
- **Domínio:** Customer
- **Descrição:** API REST para gestão de endereços de entrega
```
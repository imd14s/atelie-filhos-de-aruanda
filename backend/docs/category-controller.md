# Especificação: CategoryController

## 1. Objetivo
API REST para gestão de categorias de produtos. Permite criar, listar, atualizar e remover categorias.

## 2. Localização no Projeto
```
backend/src/main/java/com/atelie/ecommerce/api/catalog/category/
├── CategoryController.java
├── dto/
│   ├── CategoryResponse.java
│   └── CreateCategoryRequest.java
```

## 3. Tecnologias e Plugins
- **Framework:** Spring Boot 3.x
- **Segurança:** Spring Security com @PreAuthorize
- **Swagger:** OpenAPI com @ApiResponses
- **Validation:** Jakarta Validation

## 4. Dependências Relacionadas
- `CategoryService` - Lógica de gestão de categorias

## 5. Contrato de Interface (API)

### Endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| POST | `/api/categories` | Criar nova categoria (admin) |
| GET | `/api/categories` | Listar categorias com paginação |
| GET | `/api/categories/{id}` | Buscar categoria por ID |
| PUT | `/api/categories/{id}` | Atualizar categoria (admin) |
| DELETE | `/api/categories/{id}` | Remover categoria (admin) |

### Autenticação
- `POST`, `PUT`, `DELETE`: Requires ADMIN role
- `GET`: Public (authenticated)

### POST /api/categories

#### Request (CreateCategoryRequest)
```json
{
  "name": "Vestidos",
  "active": true
}
```

#### Response (CategoryResponse)
```json
{
  "id": "uuid-categoria",
  "name": "Vestidos",
  "active": true
}
```

#### Responses
| Status | Descrição |
|--------|------------|
| 201 Created | Categoria criada |
| 400 Bad Request | Dados inválidos |
| 409 Conflict | Categoria com mesmo nome já existe |

### GET /api/categories

#### Response (Page<CategoryResponse>)
```json
{
  "content": [
    {
      "id": "uuid-categoria",
      "name": "Vestidos",
      "active": true
    }
  ],
  "totalElements": 10,
  "totalPages": 1,
  "size": 20
}
```

### GET /api/categories/{id}

#### Response (CategoryResponse)
```json
{
  "id": "uuid-categoria",
  "name": "Vestidos",
  "active": true
}
```

### PUT /api/categories/{id}

#### Request (CreateCategoryRequest)
```json
{
  "name": "Vestidos Femininos",
  "active": true
}
```

#### Response
```json
{
  "id": "uuid-categoria",
  "name": "Vestidos Femininos",
  "active": true
}
```

### DELETE /api/categories/{id}

#### Response
- **204 No Content:** Categoria removida
- **400 Bad Request:** Categoria padrão não pode ser excluída
- **404 Not Found:** Categoria não encontrada

## 6. Regras de Negócio

| Regra | Descrição |
|-------|-----------|
| **Nome único** | Cada categoria deve ter nome único no sistema |
| **Categoria padrão** | Não pode ser excluída (protegida) |
| **Ativo/Inativo** | Categorias inativas não aparecem no frontend |
| **Slug** | Gerado automaticamente a partir do nome |

---

*Última atualização: 06/04/2026*
*Documento gerado conforme skill docs.md*

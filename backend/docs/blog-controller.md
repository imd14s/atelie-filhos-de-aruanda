# Especificação: BlogController

## 1. Objetivo
API REST pública para gestão de artigos do blog. Permite listar categorias, posts, comentários e adicionar novos comentários.

## 2. Localização no Projeto
```
backend/src/main/java/com/atelie/ecommerce/api/blog/
├── BlogController.java
├── dto/
│   ├── BlogPostResponse.java
│   ├── BlogCategoryResponse.java
│   ├── BlogCommentResponse.java
│   ├── BlogCommentRequest.java
│   └── BlogPostProductDto.java
└── mapper/
    └── BlogMapper.java
```

## 3. Tecnologias e Plugins
- **Framework:** Spring Boot 3.x
- **Segurança:** Spring Security com @PreAuthorize (apenas para comments)
- **Swagger:** OpenAPI @Tag e @Operation

## 4. Dependências Relacionadas
- `BlogService` - Lógica de gestão do blog

## 5. Contrato de Interface (API)

### Endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| GET | `/api/blog/categories` | Listar categorias ativas do blog |
| GET | `/api/blog/posts` | Listar artigos com paginação e filtro |
| GET | `/api/blog/posts/{id}` | Buscar artigo por ID |
| GET | `/api/blog/posts/{postId}/comments` | Listar comentários de um artigo |
| POST | `/api/blog/posts/{postId}/comments` | Adicionar comentário (autenticado) |

### Autenticação
- Todos os endpoints de leitura são públicos
- `POST /comments`: Requires JWT authentication

### GET /api/blog/categories

#### Response (List<BlogCategoryResponse>)
```json
[
  {
    "id": "uuid-categoria",
    "name": "Moda Feminina",
    "slug": "moda-feminina"
  }
]
```

### GET /api/blog/posts

#### Query Parameters
| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| category | String | Filtro por categoria (opcional) |
| pageable | Pageable | Paginação |

#### Response (Page<BlogPostResponse>)
```json
{
  "content": [
    {
      "id": "uuid-post",
      "title": "Tendências de Verão 2026",
      "slug": "tendencias-verao-2026",
      "summary": "Resumo do artigo...",
      "content": "Conteúdo completo...",
      "imageUrl": "https://imagem.jpg",
      "authorName": "Maria Silva",
      "publishedAt": "2026-03-15T10:00:00",
      "category": {...},
      "products": [
        {
          "productId": "uuid-produto",
          "position": 1,
          "name": "Vestido Floral",
          "price": 189.90,
          "imageUrl": "https://imagem.jpg"
        }
      ]
    }
  ]
}
```

### GET /api/blog/posts/{id}

#### Response (BlogPostResponse)
```json
{
  "id": "uuid-post",
  "title": "Tendências de Verão 2026",
  "slug": "tendencias-verao-2026",
  "content": "Conteúdo completo do artigo...",
  "imageUrl": "https://imagem.jpg",
  "authorName": "Maria Silva",
  "publishedAt": "2026-03-15T10:00:00",
  "category": {...},
  "products": [...]
}
```

### GET /api/blog/posts/{postId}/comments

#### Response (Page<BlogCommentResponse>)
```json
{
  "content": [
    {
      "id": "uuid-comentario",
      "userName": "João Silva",
      "userPhotoUrl": "https://foto.jpg",
      "content": "Ótimo artigo!",
      "createdAt": "2026-04-01T14:30:00"
    }
  ]
}
```

### POST /api/blog/posts/{postId}/comments

#### Request (BlogCommentRequest)
```json
{
  "content": "Excelente artigo! Parabéns pelo conteúdo."
}
```

#### Response (BlogCommentResponse)
```json
{
  "id": "uuid-comentario",
  "userName": "João Silva",
  "userPhotoUrl": "https://foto.jpg",
  "content": "Excelente artigo! Parabéns pelo conteúdo.",
  "createdAt": "2026-04-06T15:00:00"
}
```

## 6. Regras de Negócio

| Regra | Descrição |
|-------|-----------|
| **Posts ativos** | Apenas posts com `active=true` são retornados |
| **Categorias** | Apenas categorias ativas listadas |
| **Comentários** | Apenas comentários APPROVED são listados |
| **Produtos vinculados** | Posts podem ter produtos relacionados para cross-sell |

---

*Última atualização: 06/04/2026*
*Documento gerado conforme skill docs.md*

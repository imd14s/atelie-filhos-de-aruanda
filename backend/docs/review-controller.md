# Especificação: ReviewController

## 1. Objetivo
API REST para gestão de avaliações de produtos. Permite criar, listar e verificar avaliações de produtos purchased.

## 2. Localização no Projeto
```
backend/src/main/java/com/atelie/ecommerce/api/catalog/review/
├── ReviewController.java
├── dto/
│   ├── ReviewCreateRequest.java
│   ├── ReviewResponse.java
│   └── ReviewMediaRequest.java
└── mapper/
    └── ReviewMapper.java
```

## 3. Tecnologias e Plugins
- **Framework:** Spring Boot 3.x
- **Segurança:** Spring Security com @PreAuthorize
- **Swagger:** OpenAPI @Tag e @Operation

## 4. Dependências Relacionadas
- `ReviewService` - Lógica de avaliações
- `ProductService` - Dados do produto para resposta
- `ReviewMapper` - Mapeamento de objetos

## 5. Contrato de Interface (API)

### Endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| POST | `/api/catalog/reviews` | Criar avaliação de produto |
| GET | `/api/catalog/reviews/product/{productId}` | Listar avaliações de um produto |
| GET | `/api/catalog/reviews/me` | Listar avaliações do usuário |
| GET | `/api/catalog/reviews/me/pending` | Listar produtos pendentes de avaliação |
| GET | `/api/catalog/reviews/status` | Verificar se produto já foi avaliado |

### Autenticação
- `POST`, `GET /me`, `GET /me/pending`, `GET /status`: Requires JWT authentication
- `GET /product/{productId}`: Public endpoint

### POST /api/catalog/reviews

#### Request (ReviewCreateRequest)
```json
{
  "productId": "uuid-produto",
  "orderId": "uuid-pedido",
  "rating": 5,
  "comment": "Produto excelente, recomendo!",
  "media": [
    {
      "url": "https://imagem.jpg",
      "type": "IMAGE"
    }
  ]
}
```

#### Response (ReviewResponse)
```json
{
  "id": "uuid-avaliacao",
  "productId": "uuid-produto",
  "orderId": "uuid-pedido",
  "userId": "uuid-usuario",
  "userName": "João Silva",
  "userPhoto": "https://foto.jpg",
  "rating": 5,
  "comment": "Produto excelente, recomendo!",
  "media": [...],
  "status": "APPROVED",
  "createdAt": "2026-04-06T10:30:00"
}
```

### GET /api/catalog/reviews/product/{productId}

#### Response (Page<ReviewResponse>)
```json
{
  "content": [
    {
      "id": "uuid-avaliacao",
      "productId": "uuid-produto",
      "userName": "João Silva",
      "rating": 5,
      "comment": "Ótimo produto!",
      "media": [...],
      "status": "APPROVED",
      "createdAt": "2026-04-06T10:30:00"
    }
  ]
}
```

### GET /api/catalog/reviews/me/pending

#### Response (List<PendingReviewProduct>)
```json
[
  {
    "orderId": "uuid-pedido",
    "productId": "uuid-produto",
    "productName": "Produto Exemplo",
    "productImage": "https://imagem.jpg",
    "purchasedAt": "2026-03-15T14:00:00"
  }
]
```

## 6. Regras de Negócio

| Regra | Descrição |
|-------|-----------|
| **Rating** | Inteiro de 1 a 5 estrelas |
| **Mídia** | Suporta imagens e vídeos (opcional) |
| **Status** | PENDING → APPROVED (ou REJECTED via moderação) |
| **Uma avaliação por pedido/produto** | Usuário só pode avaliar um produto específico uma vez por pedido |
| **Pendentes** | Lista produtos comprados mas ainda não avaliados |

### Response Codes
| Status | Descrição |
|--------|------------|
| 201 Created | Avaliação criada com sucesso |
| 200 OK | Lista retornada com sucesso |
| 400 Bad Request | Dados inválidos |
| 401 Unauthorized | Token inválido |
| 409 Conflict | Avaliação já existente para este pedido/produto |

---

*Última atualização: 06/04/2026*
*Documento gerado conforme skill docs.md*

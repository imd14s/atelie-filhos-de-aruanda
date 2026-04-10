# Especificação: ProductFavoriteController

## 1. Objetivo
API REST para gestão de produtos favoritos dos usuários. Permite adicionar, remover, listar e ver ranking de produtos favoritados.

## 2. Localização no Projeto
```
backend/src/main/java/com/atelie/ecommerce/api/marketing/
├── ProductFavoriteController.java
├── dto/
│   ├── FavoriteRequest.java
│   ├── FavoriteResponseDTO.java
│   └── FavoriteRankingDTO.java
```

## 3. Tecnologias e Plugins
- **Framework:** Spring Boot 3.x
- **Segurança:** Spring Security com @PreAuthorize
- **Validation:** Jakarta Validation

## 4. Dependências Relacionadas
- `ProductFavoriteService` - Lógica de gestão de favoritos

## 5. Contrato de Interface (API)

### Endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| GET | `/api/favorites` | Listar favoritos do usuário |
| POST | `/api/favorites` | Adicionar/remover favorito (toggle) |
| DELETE | `/api/favorites/{productId}` | Remover favorito |
| GET | `/api/favorites/ranking` | Listar ranking de favoritos |

### Autenticação
- `GET /favorites`, `POST`, `DELETE`: Requires JWT authentication
- `GET /ranking`: Public endpoint

### GET /api/favorites

#### Response (List<FavoriteResponseDTO>)
```json
[
  {
    "userId": "uuid-usuario",
    "productId": "uuid-produto",
    "productName": "Vestido Floral",
    "productImage": "https://imagem.jpg",
    "productPrice": 189.90,
    "createdAt": "2026-04-01T10:00:00"
  }
]
```

### POST /api/favorites

#### Request (FavoriteRequest)
```json
{
  "productId": "uuid-produto"
}
```

#### Response (FavoriteResponseDTO)
```json
{
  "userId": "uuid-usuario",
  "productId": "uuid-produto",
  "productName": "Vestido Floral",
  "productImage": "https://imagem.jpg",
  "productPrice": 189.90,
  "createdAt": "2026-04-06T15:30:00"
}
```

### DELETE /api/favorites/{productId}

#### Response
- **204 No Content:** Favorito removido

### GET /api/favorites/ranking

#### Response (List<FavoriteRankingDTO>)
```json
[
  {
    "productId": "uuid-produto-1",
    "productName": "Vestido Floral",
    "productImage": "https://imagem.jpg",
    "productPrice": 189.90,
    "favoriteCount": 150
  }
]
```

## 6. Regras de Negócio

| Regra | Descrição |
|-------|-----------|
| **Toggle** | POST adiciona se não existe, remove se já existe |
| **Um favorito por usuário/produto** |unique constraint |
| **Ranking** | Ordenado por quantidade de favoritos (decrescente) |
| **Dados do produto** |Nome, imagem e preço são copiados no momento da adição |

---

*Última atualização: 06/04/2026*
*Documento gerado conforme skill docs.md*

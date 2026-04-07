# Especificação: Cart Controller

## 1. Objetivo
API REST para gestão do carrinho de compras do usuário autenticado. Permite consultar, sincronizar e limpar itens do carrinho.

## 2. Localização no Projeto
```
backend/src/main/java/com/atelie/ecommerce/api/cart/
├── CartController.java
├── dto/
│   ├── CartItemSyncRequestDTO.java
│   └── CartResponseDTO.java
└── mapper/
    └── CartMapper.java
```

## 3. Tecnologias e Plugins
- **Framework:** Spring Boot 3.x
- **Segurança:** Spring Security com @PreAuthorize
- **MapStruct:** Conversão domínio <-> DTO

## 4. Dependências Relacionadas
- `CartService` - Gestão do carrinho
- `CartMapper` - Mapeamento de objetos

## 5. Contrato de Interface (API)

### Endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| GET | `/api/cart` | Obter carrinho atual do usuário |
| PUT | `/api/cart` | Sincronizar itens do carrinho |
| DELETE | `/api/cart` | Limpar carrinho |

### Autenticação
Todos os endpoints exigem autenticação JWT via `@PreAuthorize("isAuthenticated()")`

### GET /api/cart

#### Response (CartResponseDTO)
```json
{
  "userId": "uuid-usuario",
  "items": [
    {
      "id": "uuid-item",
      "variantId": "uuid-variante",
      "quantity": 2,
      "productName": "Produto Exemplo",
      "productImage": "https://imagem.jpg",
      "price": 99.90
    }
  ],
  "totalItems": 2,
  "totalValue": 199.80
}
```

### PUT /api/cart

#### Request (CartItemSyncRequestDTO[])
```json
[
  {
    "id": null,
    "variantId": "uuid-variante-1",
    "quantity": 2
  },
  {
    "id": null,
    "variantId": "uuid-variante-2",
    "quantity": 1
  }
]
```

#### Responses
| Status | Descrição |
|--------|------------|
| 200 OK | Carrinho sincronizado com sucesso |
| 400 Bad Request | Dados inválidos |
| 401 Unauthorized | Token inválido |

### DELETE /api/cart

#### Response
- **204 No Content:** Carrinho limpo com sucesso

## 6. Regras de Negócio

1. **Limite de itens:** Máximo 50 itens por carrinho
2. **Quantidade por SKU:** Máximo 99 unidades por variante
3. **Sincronização:** Substitui carrinho existente pelos itens enviados

## 7. Testes e Garantia de Qualidade

### Cenários de Sucesso
- [CF] Obter carrinho com itens
- [CF] Obter carrinho vazio
- [CF] Sincronizar carrinho com novos itens
- [CF] Limpar carrinho

### Cenários de Falha
- [FE] Limite de itens excedido
- [FE] Quantidade máxima por SKU excedida

## 8. Variáveis de Ambiente

| Variável | Descrição |
|----------|-----------|
| JWT_SECRET | Secret para assinatura JWT |

---

*Última atualização: 06/04/2026*
*Documento gerado conforme skill docs.md*
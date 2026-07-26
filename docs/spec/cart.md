# 🛒 Shopping Cart - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Shopping Cart** gerencia o carrinho de compras com suporte a usuários autenticados (carrinho server-side) e visitantes (carrinho localStorage). O carrinho é sincronizado com o backend via PUT /api/cart, seguindo o padrão de "modificar localmente, sincronizar ao servidor". Carrinhos de guest são migrados para a conta do usuário no login.

### Problemas Resolvidos

- Carrinho perdido ao fechar o navegador (guest)
- Impossibilidade de continuar compras entre dispositivos (logado)
- Sincronização complexa entre estado local e servidor
- Perda de itens ao fazer login sem migração de carrinho
- Sem limite de quantidade por item ou total

### Objetivos

1. Carrinho server-side para usuários autenticados
2. Carrinho localStorage para visitantes (guest)
3. Migração automática do carrinho guest ao logar
4. Sincronização via PUT substitutivo (envia array completo)
5. Limites: max 99 unidades por SKU, max 50 itens totais
6. Preço sempre vindo do backend (prevenção de manipulação)
7. Estado do carrinho gerenciado via contexto React (UIContext)

## Arquitetura / Fluxo

```mermaid
sequenceDiagram
    participant U as Usuário
    participant F as Store Frontend
    participant B as Backend API
    participant DB as Banco de Dados

    Note over U, F: Fluxo 1: Guest (não logado)
    U->>F: Adiciona ao carrinho
    F->>F: Salva em localStorage
    F-->>U: Carrinho atualizado

    Note over F, B: Fluxo 2: Login com guest cart
    F->>B: POST /api/auth/login
    B-->>F: LoginResponse
    F->>F: Lê localStorage cart
    F->>B: PUT /api/cart (guest items + server items)
    B->>DB: Merge + salva carrinho
    F->>F: Limpa localStorage cart

    Note over U, F: Fluxo 3: Logado
    U->>F: Adiciona ao carrinho
    F->>F: Modifica estado local
    F->>B: PUT /api/cart (array completo)
    B->>DB: Substitui carrinho
    B-->>F: CartResponseDTO

    Note over F, B: Fluxo 4: Consulta
    F->>B: GET /api/cart
    B->>DB: Busca carrinho do usuário
    B-->>F: CartResponseDTO (items, total, itemCount)

    Note over F, B: Fluxo 5: Limpar
    F->>B: DELETE /api/cart
    B->>DB: Remove todos os itens
    B-->>F: 200 OK
```

## Projetos Envolvidos

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | CartService (CRUD, sync, merge, validação) |
| **store (frontend)** | CartDrawer, CartPage, cartService.ts, UIContext.tsx |

## APIs REST

### Cart (`/api/cart`) - Authenticated

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/cart` | Obter carrinho do usuário logado (CartResponseDTO) |
| PUT | `/api/cart` | Sincronizar carrinho (CartSyncRequest - substitui completo) |
| DELETE | `/api/cart` | Limpar carrinho |

### DTOs

**CartResponseDTO:**
```json
{
  "items": [
    {
      "variantId": "uuid",
      "productId": "uuid",
      "name": "Camiseta Azul",
      "image": "https://...",
      "price": 89.90,
      "quantity": 2
    }
  ],
  "total": 179.80,
  "itemCount": 2
}
```

**CartSyncRequest:**
```json
{
  "items": [
    { "variantId": "uuid", "quantity": 2 },
    { "variantId": "uuid", "quantity": 1 }
  ]
}
```

## Services

| Service | Responsabilidade |
|---------|------------------|
| `CartService` | CRUD de carrinho server-side, validação de limites, cálculo de total |
| `CartMigrationService` | Merge de carrinho guest + server no login |

## Regras de Negócio

### 1. Fluxo de Sincronização

1. Usuário interage com carrinho (add/remove/updateQuantity)
2. Estado modificado localmente (React state)
3. PUT /api/cart envia array completo de itens
4. Backend substitui completamente o carrinho no banco
5. Resposta contém CartResponseDTO com preços do servidor

### 2. Limites

| Regra | Limite |
|-------|--------|
| Máximo por SKU | 99 unidades |
| Máximo total de itens | 50 itens (soma quantidades) |

### 3. Preço

- Preço SEMPRE vindo do backend (CartResponseDTO.price)
- Client nunca envia preço no CartSyncRequest
- Prevenção de manipulação de preço pelo cliente
- Preço é o currente da variante no momento da consulta

### 4. Carrinho Guest (localStorage)

1. Armazenado como JSON no localStorage
2. Estrutura idêntica ao CartSyncRequest
3. Migrado ao fazer login (merge com carrinho server)
4. Carrinho local limpo após migração bem-sucedida
5. Perdido se usuário limpar localStorage ou usar outro dispositivo

### 5. Merge no Login

1. Itens do guest que existem no servidor: soma quantidades
2. Itens do guest que não existem: adicionados
3. Respeita limites (max 99 por SKU, max 50 total)
4. Se excede limite, prioriza itens do servidor

### 6. Checkout vs Carrinho

- Cupom NÃO é validado no carrinho
- Cupom validado apenas no checkout (POST /api/checkout)
- Carrinho armazena apenas variantes e quantidades

## Frontend Components

### Store (Frontend)

- **CartDrawer**: Slide-out panel com itens do carrinho, quantidades, total
- **CartPage**: Página completa do carrinho com lista de itens, CupomField (futuro), botão de checkout
- **cartService.ts**: get, save, add, remove, updateQuantity, clear, migrate
- **UIContext.tsx**: Contexto React que gerencia estado do carrinho e drawer open/close

### Fluxo de Interação (Store)

1. User clica "Adicionar ao Carrinho" → cartService.add(variantId, quantity)
2. CartDrawer abre automaticamente (UIContext)
3. User pode ajustar quantidade ou remover itens no drawer
4. "Ver Carrinho" → CartPage com lista completa
5. "Finalizar Compra" → redireciona para CheckoutPage

## Security Considerations

- Preço manipulado pelo cliente é ignorado (price vem do backend)
- Autenticação necessária para endpoints /api/cart
- Validação de limites no backend (não confiar no client)
- Proteção contra usuário acessar carrinho de outro (autenticação JWT)
- Carrinho guest é responsabilidade do frontend (sem exposição a terceiros)

## Environment Variables

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `CART_MAX_ITEMS_PER_SKU` | Máximo por SKU (default: 99) | Não |
| `CART_MAX_TOTAL_ITEMS` | Máximo total de itens (default: 50) | Não |

## Test DDT Scenarios

| Cenário | Pré-condição | Ação | Resultado Esperado |
|---------|-------------|------|-------------------|
| Adicionar ao carrinho logado | Usuário autenticado | cartService.add → PUT /api/cart | 200 + CartResponseDTO |
| Exceder limite por SKU | 99 itens do mesmo SKU | PUT /api/cart com qty 100 | 400 Bad Request |
| Exceder limite total | 50 itens no carrinho | PUT /api/cart com mais 1 | 400 Bad Request |
| Carrinho vazio | Sem itens | GET /api/cart | 200 + items:[] |
| Migração guest → login | Guest tem itens no localStorage | Login → PUT /api/cart | Carrinho migrado |
| Acesso sem autenticação | Sem cookie | GET /api/cart | 401 Unauthorized |

---

## Bloco para MASTER_INDEX.md

```markdown
### 🛒 Shopping Cart
- **Arquivo:** `docs/spec/cart.md`
- **Domínio:** Sales / Cart
- **Descrição:** Carrinho de compras server-side com fallback localStorage, migração guest→user, sync via PUT, limite por SKU e total
```

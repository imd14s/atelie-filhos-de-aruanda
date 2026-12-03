# 🎁 Promoções da Home - Visão Global

## Visão Geral e Objetivo de Negócio

As **Promoções** são carrosséis nomeados pelo administrador, exibidos na Home da loja logo abaixo
de "Destaques do Ateliê". Cada promoção também ganha uma **página pública própria**, com o mesmo
visual do carrossel da Home.

O administrador informa apenas o **nome da promoção** no momento da criação. Esse nome vira o
**título do carrossel na loja**. Depois, clicando na linha da promoção, ele pode **renomear**,
**adicionar/remover variantes** e conferir o endereço público da página. A ordem da lista no painel
é exatamente a ordem dos carrosséis na vitrine; setas e arrastar-e-soltar reposicionam a promoção.

### Problemas resolvidos

- A Home só tinha um carrossel fixo ("Destaques do Ateliê"), sem campanhas nomeadas.
- Não havia página pública que reunisse apenas os produtos de uma campanha.
- Organizar várias campanhas exigia alteração de código, sem controle pelo painel.
- Renomear uma campanha quebrava links já divulgados.

## Arquitetura / Fluxo

```mermaid
sequenceDiagram
    participant A as Admin (Dashboard)
    participant B as Backend API
    participant DB as Banco de Dados
    participant S as Store (Home/Páginas)

    Note over A,DB: Criação e curadoria
    A->>B: POST /api/admin/promotions { name }
    B->>DB: Grava promotions com slug único e próxima posição
    A->>B: PUT /api/admin/promotions/{id}/items { variantIds }
    B->>DB: Substitui promotion_items na ordem informada

    Note over A,DB: Ordenação dos carrosséis
    A->>B: PATCH /api/admin/promotions/reorder { promotionIds }
    B->>DB: Reescreve posições 0..n-1
    A->>B: DELETE /api/admin/promotions/{id}
    B->>DB: Remove promoção + itens e fecha as posições

    Note over S,B: Vitrine
    S->>B: GET /api/home/promotions
    B->>DB: Promoções com itens ativos, na ordem salva
    B-->>S: [{ name, slug, items[variantes] }]
    S->>S: Renderiza um carrossel por promoção abaixo dos destaques
    S->>B: GET /api/home/promotions/{slug}
    B-->>S: Promoção escolhida para a página /promocao/{slug}
```

## Projetos Envolvidos no Monorepo

| Projeto | Responsabilidade |
|---------|------------------|
| `backend/` | Migration `V15`, domínio `promotion`, regras de slug/ordem/visibilidade e APIs pública/admin |
| `dashboard/` | Rota `/marketing/promotions`, criação pelo nome, edição (título + variantes), arraste de variantes para dentro do carrossel, setas e drag das promoções |
| `store/` | Serviço público, carrosséis na Home, páginas em grade `/destaques` e `/promocao(:/slug)`, sitemap |

## Modelo de Dados

Migration `V15__create_promotions.sql`.

### `promotions`

| Coluna | Tipo | Restrição | Descrição |
|--------|------|-----------|-----------|
| `id` | `uuid` | PK, default `gen_random_uuid()` | Identificador da promoção |
| `name` | `varchar(120)` | NOT NULL | Nome/título do carrossel na loja |
| `slug` | `varchar(140)` | NOT NULL, UNIQUE | Chave pública estável da página |
| `position` | `integer` | NOT NULL | Ordem do carrossel na Home (0 = primeiro) |
| `created_at` / `updated_at` | `timestamptz` | NOT NULL, default `now()` | Auditoria |

### `promotion_items`

| Coluna | Tipo | Restrição | Descrição |
|--------|------|-----------|-----------|
| `id` | `uuid` | PK, default `gen_random_uuid()` | Identificador do item |
| `promotion_id` | `uuid` | FK → `promotions(id)` ON DELETE CASCADE | Promoção dona do item |
| `variant_id` | `uuid` | FK → `product_variants(id)` ON DELETE CASCADE | Variante escolhida |
| `position` | `integer` | NOT NULL | Ordem da variante no carrossel |
| `created_at` | `timestamptz` | NOT NULL, default `now()` | Auditoria |

**Decisões:** seleção por **variante** (cor/tamanho específicos), slug gerado na criação e
**imutável** ao renomear, `UNIQUE (promotion_id, variant_id)` evita duplicatas, sem flag "ativo":
promoção vazia ou com variantes inativas fica oculta na vitrine, mas editável no painel. Sem índice
único parcial sobre campo mutável (lição das migrations V3/V11/V12/V14).

## APIs REST

| Método | Rota | Acesso | Descrição |
|--------|------|--------|-----------|
| GET | `/api/home/promotions` | público | Carrosséis visíveis, na ordem da Home |
| GET | `/api/home/promotions/{slug}` | público | Página de uma promoção (404 se vazia/inexistente) |
| GET | `/api/admin/promotions` | ADMIN | Todas as promoções, inclusive vazias |
| POST | `/api/admin/promotions` | ADMIN | Cria promoção pelo nome (201) |
| PUT | `/api/admin/promotions/{id}` | ADMIN | Renomeia mantendo slug e posição |
| DELETE | `/api/admin/promotions/{id}` | ADMIN | Exclui e fecha posições (204) |
| PATCH | `/api/admin/promotions/reorder` | ADMIN | Persiste a nova ordem |
| PUT | `/api/admin/promotions/{id}/items` | ADMIN | Substitui as variantes na ordem informada |
| GET | `/api/admin/promotions/candidates?q=&page=&size=` | ADMIN | Variantes do catálogo para curadoria |

Exemplo de criação:

```json
{ "name": "Promoção de Inverno" }
```

Resposta:

```json
{
  "id": "74da500f-d45f-4df6-b66f-3080394cf92b",
  "name": "Promoção de Inverno",
  "slug": "promocao-de-inverno",
  "position": 2,
  "items": []
}
```

## Regras de Negócio

1. O nome é obrigatório (1 a 120 caracteres) e o slug é gerado sem acentos; nomes repetidos recebem
   sufixo (`promo`, `promo-2`, ...).
2. Renomear **nunca** altera o slug nem a posição — links já divulgados continuam funcionando.
3. A ordem da lista do painel é a ordem dos carrosséis; exclusão/reordenação renumera `0..n-1`.
4. Uma promoção só aparece na Home e na página pública se tiver ao menos uma **variante ativa**.
5. Variantes repetidas são ignoradas e a validação de existência é **atômica**: um id inválido
   aborta a substituição sem apagar a seleção anterior.
6. Excluir uma promoção remove seus itens por cascata; excluir uma variante remove apenas o item.
7. O título "Destaques do Ateliê" leva a `/destaques`; o título de cada promoção leva a
   `/promocao/{slug}`.
8. A rota `/promocao` é uma vitrine única com **todas as variantes** presentes em promoções, na ordem
   curada (promoção por promoção, item por item). Variantes repetidas em mais de uma promoção aparecem
   uma única vez.
9. As páginas públicas `/destaques`, `/promocao` e `/promocao/{slug}` usam a **mesma grade de cards da
   loja** (`/loja-de-artigos-religiosos`): duas colunas no mobile, quatro no desktop. O clique no card
   abre a página do produto. A Home mantém os carrosséis.
10. No painel, o administrador arrasta variantes do catálogo para a área do carrossel e arrasta os itens
   já escolhidos para definir a ordem de exibição; setas e botão de remover continuam disponíveis.
11. A lista "Adicionar produtos" do painel é paginada (`40` variantes por página). Ao chegar ao fim da
   lista, o painel carrega a próxima página e acrescenta as variantes; uma nova busca reinicia na
   primeira página e substitui a lista anterior.
12. Na Home, cada bloco de promoção mostra, nesta ordem: título, carrossel das variantes e botão
   **"Ver todos"**, que leva à página `/promocao/{slug}` com todas as variantes da curadoria. As
   seções renderizadas alternam o fundo branco/off-white começando pelos Destaques do Ateliê; se a
   seção de destaques não existir, a primeira promoção assume o branco.

## Validação

- Backend: testes DDT do serviço (visibilidade, ordem, slug, renomeação, 404 atômico) e testes de
  integração das APIs (contrato HTTP e RBAC ADMIN).
- Dashboard: testes da tela de listagem, criação, renomeação, adição/remoção de variantes,
  exclusão, reordenação por setas/drag e paginação da lista de candidatos (scroll infinito e reset
  da busca).
- Store: testes do serviço público, das páginas `/destaques`, `/promocao` e `/promocao/:slug` e da
  Home com promoções, sem promoções, títulos linkados, botão “Ver todos” e fundos alternados.

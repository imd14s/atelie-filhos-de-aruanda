# 🏠 Home Highlights (Destaques da Home) - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Home Highlights** permite que o administrador escolha **quais variantes de produto**
aparecem no carrossel **"Destaques do Ateliê"** da página inicial da loja e **em que ordem**.

Antes desta funcionalidade, a vitrine mostrava simplesmente **os 8 primeiros produtos da listagem
geral**, sem qualquer controle pelo administrador — o que não atendia a ações sazonais
(lançamento de coleção, promoção de item específico, produto com estoque baixo).

### Problemas Resolvidos

- Curadoria da vitrine impossibilitada (o admin não escolhia o que era destaque)
- Destaque limitado ao nível de **produto pai**, quando o sortimento é definido por **variante**
  (cor/tamanho) — ex.: querer destacar apenas a vela **Vermelha / P**
- Ausência de ordem de exibição controlada (o carrossel seguia a ordem arbitrária do banco)
- Listagem de candidatos sem busca por título, cor, tamanho ou SKU

### Objetivos

1. Marcar **variantes** (não produtos) como destaque da Home
2. Definir a **ordem de exibição** no carrossel
3. Permitir **adicionar** por botão "+" **ou** arrastar-e-soltar
4. Permitir **remover** pela lixeira **ou** arrastando de volta para a listagem
5. **Sem limite** mínimo ou máximo de destaques
6. Consumir a lista curatorada na vitrine com uma única chamada pública

## Arquitetura / Fluxo

```mermaid
sequenceDiagram
    participant A as Admin (Dashboard)
    participant B as Backend API
    participant DB as Banco de Dados
    participant S as Store (Vitrine)

    Note over A,B: Fluxo 1: Curadoria
    A->>B: GET /api/admin/home-highlights/candidates?q=vela
    B->>DB: Busca variantes ativas (título/cor/tamanho/SKU)
    B-->>A: Página de candidatos

    A->>B: PUT /api/admin/home-highlights { variantIds: [...] }
    B->>DB: Valida existência + dedupe + regrava posições 0..n-1
    B-->>A: Lista persistida (com dados da variante)

    Note over S,B: Fluxo 2: Vitrine
    S->>B: GET /api/home/highlights
    B->>DB: Destaques ordenados por position
    B-->>S: Lista ordenada (apenas variantes ativas)
    S->>S: Carrossel "Destaques do Ateliê"
```

## Projetos Envolvidos no Monorepo

| Projeto | Responsabilidade |
|---------|------------------|
| `backend/` | Persistência dos destaques, regras de ordenação/deduplicação e APIs (pública e admin) |
| `dashboard/` | Tela "Destaques da Home": área de destaques (cards) + listagem de variantes com drag & drop |
| `store/` | Vitrine: consome os destaques ordenados e alimenta o carrossel da Home |

## Modelo de Dados

Tabela dedicada `home_highlights` (migration `V11__create_home_highlights.sql`):

| Coluna | Tipo | Restrição | Descrição |
|--------|------|-----------|-----------|
| `id` | `uuid` | PK, default `gen_random_uuid()` | Identificador do destaque |
| `variant_id` | `uuid` | NOT NULL, UNIQUE, FK → `product_variants(id)` ON DELETE CASCADE | Variante destacada |
| `position` | `integer` | NOT NULL | Posição na ordem de exibição (0 = primeiro) |
| `created_at` | `timestamptz` | NOT NULL, default `now()` | Data de criação |

**Decisões de modelagem (lições de `docs/MEMORIA.md`):**
- Tabela **dedicada** em vez de coluna em `product_variants`: não toca o módulo de produtos (que já
  acumulou bugs), mantém a ordem explícita e permite "inserir no meio".
- `UNIQUE (variant_id)` é chave natural imutável → aceitável no banco.
- **Não** há índice único parcial sobre flag mutável (quebraria swap dentro de um flush do Hibernate).
- `ON DELETE CASCADE`: variante excluída remove o destaque automaticamente.

## APIs REST

| Método | Rota | Acesso | Descrição |
|--------|------|--------|-----------|
| GET | `/api/home/highlights` | público | Lista ordenada dos destaques (somente variantes ativas) |
| GET | `/api/admin/home-highlights` | ADMIN | Lista ordenada dos destaques (inclui variantes inativas) |
| PUT | `/api/admin/home-highlights` | ADMIN | Substitui a lista completa (`{ variantIds: [...] }`) |
| GET | `/api/admin/home-highlights/candidates?q=&page=&size=` | ADMIN | Variantes ativas paginadas para seleção |

### Corpo da requisição de substituição

```json
{ "variantIds": ["74da500f-d45f-4df6-b66f-3080394cf92b", "e3235176-7142-4cfb-8c5e-0496778bb228"] }
```

A **ordem do array é a ordem de exibição** no carrossel da loja.

### Resposta (destaque)

```json
{
  "variantId": "74da500f-d45f-4df6-b66f-3080394cf92b",
  "productId": "e7542f6d-727c-4d4b-93f7-9663537c4eb5",
  "title": "Vela Vermelha Teste P",
  "slug": "vela-vermelha-teste-p",
  "sku": "TESTE-VELA-P",
  "color": "Vermelha",
  "size": "P",
  "price": 49.90,
  "originalPrice": 59.90,
  "imageUrl": "http://localhost:8000/api/local-media/vela.webp",
  "images": ["http://localhost:8000/api/local-media/vela.webp"],
  "media": [{ "url": "http://localhost:8000/api/local-media/vela.webp", "type": "IMAGE", "isMain": true }],
  "stock": 5,
  "active": true,
  "position": 0
}
```

## Regras de Negócio

1. O destaque é aplicado por **VARIANTE** — o admin pode destacar apenas uma cor/tamanho.
2. A **posição** define a ordem de exibição; não há limite mínimo nem máximo de itens.
3. A operação de gravação é **idempotente**: enviar a mesma lista produz o mesmo estado.
4. Ids repetidos na requisição são **deduplicados**, preservando a primeira ocorrência.
5. Variante inexistente na requisição → **404** e **nada é gravado** (a lista anterior é preservada).
6. Variante **inativa** não aparece na vitrine, mas continua marcada no painel (o admin não perde
   a ordem montada).
7. A listagem de candidatos busca por **título, cor, tamanho e SKU**, de forma acento-insensível.

## Dependências Externas Compartilhadas

Nenhuma. A funcionalidade usa apenas o PostgreSQL do projeto e as APIs internas da loja/dashboard.

## Segurança

| Item | Regra |
|------|-------|
| Vitrine (`/api/home/highlights`) | Pública (somente leitura de dados públicos do catálogo) |
| Painel (`/api/admin/home-highlights/**`) | `ROLE_ADMIN` (`@PreAuthorize` + `SecurityConfig`) |
| IDOR | O painel exige role administrativa; a vitrine não aceita ids do usuário, apenas a lista curada |
| Validação de entrada | `@NotNull` no corpo da requisição; ids validados contra o catálogo antes de gravar |

## Testes

| Camada | Arquivo | Cobertura |
|--------|---------|-----------|
| Unit (DDT) | `backend/src/test/java/.../HomeHighlightServiceDDTTest.java` | 12 cenários: ordenação, filtro de inativas, dedupe, 404, idempotência, dados expostos |
| Integração (API) | `backend/src/test/java/.../HomeHighlightControllerIntegrationTest.java` | 6 cenários: público 200, admin 200, 401 sem auth, 403 para cliente, PUT com ordem, 400 payload inválido |
| Integração (BD) | `backend/src/test/java/.../ProductVariantSearchIntegrationDDTTest.java` | 5 cenários de busca de variante (regressão do atributo `name` → `title`) |
| Unit (Dashboard) | `dashboard/src/pages/home/HomeHighlightsPage.test.tsx` | 7 cenários: listagem, botão "+", lixeira, drag & drop (adicionar/remover), reordenação, estado vazio |
| Unit (Store) | `store/src/pages/Home.test.tsx` | 3 cenários: ordem exibida, seção oculta sem destaques, normalização do destaque |

## Fichas Técnicas

- Dashboard: `dashboard/docs/home-highlights.md`
- Store: `store/docs/home-highlights.md`
- Backend: `backend/docs/home-highlights.md`

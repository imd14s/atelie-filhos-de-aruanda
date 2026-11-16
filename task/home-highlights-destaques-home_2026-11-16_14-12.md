# Controle dos Destaques da Home (carrossel "Destaques do Ateliê")

**Data de Criação:** 2026-11-16 14:12
**Agente:** OpenCode (minimax-m3.1-flash-free)
**Branch:** `feat/home-highlights` (a partir da `dev`)
**Status:** ✅ IMPLEMENTADO — validado em dev (23 testes backend, 7 dashboard, 3 store + suítes completas verdes)

---

## Objetivo (linguagem de negócio)

Permitir que o administrador escolha **quais variantes de produto** aparecem no carrossel
"Destaques do Ateliê" da página inicial da loja, e em **qual ordem**. Hoje o carrossel mostra
simply os 8 primeiros produtos da listagem geral, sem nenhum controle.

A nova tela **"Destaques da Home"** (no dashboard, no lugar do link "Novo Produto") mostra:

- **No topo:** o espaço com os destaques marcados, em **cards resumidos** (foto, título truncado,
  SKU, cor, tamanho) com o ícone de lixeira no canto superior direito.
- **Abaixo:** a **listagem em formato de lista** de **todas as variantes** (não só os produtos-pai,
  porque o admin pode querer destacar apenas uma cor/tamanho), com foto, título truncado, SKU, cor,
  tamanho, preço, estoque e o ícone **"+"** no canto superior direito.

Regras de interação:

1. **Duas formas de adicionar:** arrastar a variante da listagem para o espaço de destaques, ou
   clicar no ícone "+" da variante.
2. Ao adicionar, o item **sume da listagem de baixo**.
3. **A ordem dos itens no espaço é a ordem de exibição** no carrossel da loja; é possível
   reordenar arrastando.
4. **Duas formas de remover:** arrastar o card de volta para a listagem de baixo, ou clicar na
   lixeira. Ao remover, a variante **reaparece na listagem** e é **desmarcada**.
5. **Sem limite mínimo nem máximo** de quantidade de destaques.
6. A marcação é **por variante** (não por produto-pai).

---

## Hierarquia de Verdade

Banco de Dados → Testes Backend → Backend → Testes Frontend → Frontend

---

## Arquivos a Criar/Modificar

### Backend — infraestrutura
| Arquivo | Ação |
|---|---|
| `backend/src/main/resources/db/migration/V11__create_home_highlights.sql` | **novo** — tabela `home_highlights` |
| `backend/src/main/java/com/atelie/ecommerce/infrastructure/persistence/home/HomeHighlightEntity.java` | **novo** |
| `backend/src/main/java/com/atelie/ecommerce/infrastructure/persistence/home/JpaHomeHighlightRepository.java` | **novo** |
| `backend/src/main/java/com/atelie/ecommerce/infrastructure/persistence/home/HomeHighlightPersistenceMapper.java` | **novo** (MapStruct) |
| `backend/src/main/java/com/atelie/ecommerce/infrastructure/persistence/home/HomeHighlightRepositoryAdapter.java` | **novo** |

### Backend — domain
| Arquivo | Ação |
|---|---|
| `backend/src/main/java/com/atelie/ecommerce/domain/catalog/model/HomeHighlight.java` | **novo** |
| `backend/src/main/java/com/atelie/ecommerce/domain/catalog/repository/HomeHighlightRepository.java` | **novo** (port) |

### Backend — application
| Arquivo | Ação |
|---|---|
| `backend/src/main/java/com/atelie/ecommerce/application/service/catalog/home/HomeHighlightService.java` | **novo** |
| `backend/src/main/java/com/atelie/ecommerce/application/dto/catalog/home/HomeHighlightResponse.java` | **novo** |
| `backend/src/main/java/com/atelie/ecommerce/application/dto/catalog/home/UpdateHomeHighlightsRequest.java` | **novo** |

### Backend — api
| Arquivo | Ação |
|---|---|
| `backend/src/main/java/com/atelie/ecommerce/api/catalog/home/HomeHighlightController.java` | **novo** (público) |
| `backend/src/main/java/com/atelie/ecommerce/api/admin/AdminHomeHighlightController.java` | **novo** (ADMIN) |
| `backend/src/main/java/com/atelie/ecommerce/infrastructure/config/security/SecurityConfig.java` | **modificado** — `GET /api/home/**` → `permitAll` |
| `backend/src/main/java/com/atelie/ecommerce/infrastructure/persistence/product/ProductVariantSpecification.java` | **modificado** — **fix** `root.get("name")` → `root.get("title")` |

### Dashboard
| Arquivo | Ação |
|---|---|
| `dashboard/src/pages/home/HomeHighlightsPage.tsx` | **novo** — a tela |
| `dashboard/src/pages/home/HomeHighlightsPage.test.tsx` | **novo** — testes |
| `dashboard/src/services/HomeHighlightService.ts` | **novo** — chamadas de API |
| `dashboard/src/types/homeHighlight.ts` | **novo** — tipos TS |
| `dashboard/src/App.tsx` | **modificado** — rota `/home-highlights` |
| `dashboard/src/components/layout/DashboardLayout.tsx` | **modificado** — menu: sai "Novo Produto", entra "Destaques da Home" |

### Store
| Arquivo | Ação |
|---|---|
| `store/src/services/productService.ts` | **modificado** — `getHomeHighlights()` |
| `store/src/pages/Home.tsx` | **modificado** — consome os destaques |
| `store/src/pages/__tests__/Home.test.tsx` | **novo/ajuste** — testes |

### Documentação
`docs/spec/home-highlights.md` (novo) · `docs/MASTER_INDEX.md` · `docs/MAP_SCHEMA.md` ·
`docs/spec/catalog.md` · `docs/MEMORIA.md` · `dashboard/docs/home-highlights.md` (novo) ·
`store/docs/home-highlights.md` (novo)

---

## Especificação Técnica

### 1. Banco de dados — `V11__create_home_highlights.sql`

```sql
CREATE TABLE IF NOT EXISTS public.home_highlights (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    variant_id uuid NOT NULL,
    position integer NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    CONSTRAINT home_highlights_pkey PRIMARY KEY (id),
    CONSTRAINT uq_home_highlights_variant UNIQUE (variant_id),
    CONSTRAINT fk_home_highlights_variant FOREIGN KEY (variant_id)
        REFERENCES public.product_variants (id) ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS idx_home_highlights_position ON public.home_highlights (position);
```

**Decisões e lições aplicadas (docs/MEMORIA.md):**
- Tabela **dedicada** em vez de coluna em `product_variants`: não toca o módulo de produtos (que já
  acumulou bugs), mantém a ordem explícita e permite "inserir no meio".
- `UNIQUE (variant_id)` é chave natural imutável → aceitável no banco.
- **NÃO** criar índice único parcial sobre flag mutável (quebra swap dentro de um flush do Hibernate).
- `ON DELETE CASCADE`: variante excluída remove o destaque.
- `IF NOT EXISTS` porque o perfil `dev` usa `ddl-auto: update` (Hibernate pode criar a tabela antes).

### 2. Backend

**Endpoints**

| Método | Rota | Regra | Descrição |
|---|---|---|---|
| GET | `/api/home/highlights` | público | Lista ordenada dos destaques (variantes ativas) |
| GET | `/api/admin/home-highlights` | ADMIN | Lista ordenada dos destaques (admin, inclui inativas com aviso) |
| PUT | `/api/admin/home-highlights` | ADMIN | Substitui atomicamente a lista ordenada (`{ variantIds: [...] }`) |
| GET | `/api/admin/home-highlights/candidates?q=&page=&size=` | ADMIN | Variantes ativas paginadas para a listagem de baixo |

**Regras de negócio (HomeHighlightService)**
- `listHighlights()`: ordena por `position` ASC; **endpoint público** filtra variantes inativas.
- `replaceHighlights(List<UUID> variantIds)`:
  - valida que **todas** as variantes existem (404 `NotFoundException` caso contrário);
  - **deduplica** a lista preservando a primeira ocorrência;
  - regrava as posições de 0..n-1 na ordem recebida (idempotente).
- `listCandidates(q, pageable)`: reutiliza `ProductVariantService.searchAndFilterVariants`
  (com o fix de `name` → `title`).

**DTO `HomeHighlightResponse`**: `variantId`, `productId`, `title`, `slug`, `sku`, `color`, `size`,
`price`, `originalPrice`, `imageUrl`, `images`, `media`, `stock`, `active`, `position`.

**SecurityConfig**: `.requestMatchers(HttpMethod.GET, "/api/home/**").permitAll()`

**Fix `ProductVariantSpecification.java:32`**: `root.get("name")` → `root.get("title")`.
A entity `ProductVariantEntity` **não possui** o atributo `name` (a coluna `name` existe no banco
mas não é mapeada) → qualquer busca por `q` em variantes estoura `IllegalArgumentException` em
runtime. O DDT existente nunca passa `query` no modo variante, por isso o bug passou despercebido.

### 3. Dashboard — tela "Destaques da Home"

**Estrutura**
```
[ Título "Destaques da Home" + contador "N destaques" + instrução ]
[ Zona de destaques ]            <- grid de cards resumidos (drop target)
[ Busca ]
[ Listagem de variantes ]        <- linhas (drop target de remoção)
```

**Card de destaque**: foto (`getImageUrl`), título com `truncate`, SKU, cor, tamanho, botão
`Trash2` no canto superior direito (mesmas classes do `ProductsPage.tsx:485-491`).

**Linha da listagem**: foto 40x40, título com `truncate`, badge de SKU, badge de cor, badge de
tamanho, preço, estoque, botão `Plus` no canto superior direito.

**Drag & drop**: HTML5 nativo (padrão já usado em `BlogPostForm.tsx:591-619`) — **sem dependência
nova**. `draggable`, `onDragStart`, `onDragOver` com `preventDefault()`, `onDrop`, `onDragEnd`.

**Persistência**: a cada ação (add/remove/reorder) chama `PUT /api/admin/home-highlights` com a
lista completa ordenada (idempotente). Update otimista + `addToast` (sucesso/erro) via
`useToast()`; em erro, recarrega a lista do servidor.

**Responsividade**: grid de destaques `grid-cols-2 sm:grid-cols-3 lg:grid-cols-4`; tabela vira
lista em mobile (mesmo padrão da tela de produtos).

### 4. Store — a vitrine obedece o admin

`Home.tsx` passa a consumir `GET /api/home/highlights` e mapeia cada variante para o pseudo-produto
esperado pelo `ProductCard`:

```ts
{
  id: variant.productId, name: variant.title, title: variant.title, slug: variant.slug,
  price: variant.price, originalPrice: variant.originalPrice, stock: variant.stock,
  images: variant.images, imageUrl: variant.imageUrl, media: variant.media,
  categoryId: null, description: variant.description,
  variants: [{ ...variant, name: variant.title }],
  parentVariantId: variant.id
}
```

- `Carousel.tsx` **não muda** (continua recebendo `Product[]`).
- Se **não houver** destaques marcados, a seção é **ocultada** (mesmo padrão do bloco de blog:
  `{(loading || items.length > 0) && ...}`) — não voltar a mostrar 8 produtos aleatórios, o que
  anularia o controle.

---

## Critérios de Aceitação

### Backend
- [ ] `GET /api/home/highlights` devolve os destaques **na ordem definida**, sem variante inativa
- [ ] `GET /api/home/highlights` responde 200 sem autenticação
- [ ] `PUT /api/admin/home-highlights` substitui a lista e renumera as posições
- [ ] `PUT` com variante inexistente → 404; com ids duplicados → deduplicado
- [ ] `PUT` sem autenticação → 401; com `ROLE_CUSTOMER` → 403; com `ROLE_ADMIN` → 200
- [ ] `GET /api/admin/home-highlights/candidates?q=` filtra por título/cor/tamanho **sem exceção**
- [ ] Migration V11 aplica sem erro no boot (Flyway)

### Dashboard
- [ ] O item "Novo Produto" some do menu e "Destaques da Home" entra
- [ ] A rota `/home-highlights` abre a nova tela (protegida por `PrivateRoute`)
- [ ] "+" adiciona o item ao espaço de destaques e ele **some da listagem de baixo**
- [ ] Arrastar da listagem para o espaço também adiciona
- [ ] Lixeira remove o destaque e a variante **reaparece** na listagem de baixo
- [ ] Arrastar o card de volta para a listagem também remove
- [ ] Arrastar entre cards reordena e a nova ordem é enviada ao backend
- [ ] Espaço de destaques em **cards** (foto, título truncado, SKU, cor, tamanho)
- [ ] Listagem de baixo em **formato de lista** com as mesmas informações
- [ ] Feedback de loading/sucesso/erro e estado vazio em ambos os blocos

### Store
- [ ] A Home exibe os destaques na ordem definida pelo admin
- [ ] A seção fica oculta quando não há destaques marcados
- [ ] Cada item navega para o produto correto (slug da variante)

### Qualidade
- [ ] `mvn clean compile` sem erros (Checkstyle + PMD limpos)
- [ ] Suíte de testes do backend verde
- [ ] `npm run typecheck` e `npm run lint` limpos em store e dashboard
- [ ] Testes unitários de store e dashboard verdes
- [ ] `docs/spec/home-highlights.md` reflete 100% da implementação

# 🏷️ Product Catalog - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Product Catalog** gerencia o catálogo completo de produtos, incluindo CRUD de produtos e variantes, categorias, avaliações, busca textual, geração de conteúdo por IA, remoção de fundo de imagens e feed para Google Shopping. Suporta produtos com múltiplas variantes (tamanho, cor), cada uma com preço, estoque e SKU próprios.

### Problemas Resolvidos

- Catálogo de produtos sem estrutura de variantes
- Busca ineficiente sem normalização de texto (acentos, plural)
- Categorização manual sem hierarquia
- Avaliações sem moderação
- Conteúdo de produto descritivo demorado para criar
- Imagens de produto sem tratamento profissional (background removal)
- Sem integração com Google Shopping para vitrine gratuita

### Objetivos

1. CRUD completo de produtos com variantes (tamanho, cor)
2. Upload de múltiplas imagens por produto
3. Categorização hierárquica
4. Busca textual tokenizada com accent-insensitive e plural-stripped
5. Avaliações de produtos com moderação ADMIN
6. Geração de conteúdo por IA (descrições, SEO)
7. Remoção de fundo de imagens por IA
8. Feed XML RSS 2.0 para Google Shopping com cache de 1h
9. Ativação/desativação de produtos e alertas

## Arquitetura / Fluxo

```mermaid
sequenceDiagram
    participant S as Store Frontend
    participant D as Dashboard Admin
    participant B as Backend API
    participant DB as Banco de Dados
    participant AI as AI Service

    Note over D, B: Fluxo 1: Gestão de Produtos (ADMIN/EMPLOYEE)
    D->>B: POST /api/products (multipart: product JSON + images)
    B->>DB: Cria produto + variantes
    B->>DB: Cria registros de mídia
    B-->>D: ProductResponse

    D->>B: PUT /api/products/{id} (multipart)
    B->>DB: Atualiza produto
    B-->>D: ProductResponse

    D->>B: PATCH /api/products/{id}
    B->>DB: Atualização parcial (Map)
    B-->>D: ProductResponse

    Note over D, B: Fluxo 2: Variantes
    D->>B: POST /api/products/{id}/variants
    B->>DB: Cria variante
    D->>B: PATCH /api/products/{id}/variants/{variantId}
    B->>DB: Atualiza preço/estoque/SKU

    Note over S, B: Fluxo 3: Busca
    S->>B: GET /api/products?q=camiseta+azul
    B->>B: Tokeniza, strip plural, accent-insensitive
    B->>DB: AND entre tokens, OR entre campos
    B-->>S: Lista de produtos

    Note over S, B: Fluxo 4: Categorias
    S->>B: GET /api/categories
    B-->>S: Lista de categorias

    Note over S, B: Fluxo 5: Avaliações
    S->>B: POST /api/catalog/reviews
    B->>DB: Cria avaliação
    S->>B: GET /api/catalog/reviews?productId=X
    B-->>S: Avaliações do produto

    Note over D, B: Fluxo 6: IA
    D->>B: POST /api/products/ai/generate-content
    B->>AI: Gera descrições
    AI-->>B: Conteúdo gerado
    B-->>D: Sugestões

    D->>B: POST /api/products/{id}/ai-background-removals
    B->>AI: Remove fundo
    AI-->>B: Imagem processada
    B-->>D: URL da nova imagem

    Note over B: Fluxo 7: Google Shopping Feed
    B->>DB: Busca produtos ativos
    B->>B: Gera XML RSS 2.0 (Jsoup HTML stripping)
    B-->>S: XML cacheado por 1h
```

## Projetos Envolvidos

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | ProductService, VariantService, CategoryService, ReviewService, CatalogAIService, ProductFeedService, ProductSpecification |
| **store (frontend)** | ShopPage, ProductPage, CategoryPage, FilterSidebar, ProductCard, ShippingCalculator, ProductPaymentBox, Reviews section |
| **dashboard (admin)** | ProductForm (VariantsManager, MediaGallery), ProductsPage, CategoriesPage |

## APIs REST

### Products (`/api/products`) - Público (GET) / ADMIN+EMPLOYEE (POST/PUT/DELETE)

| Método | Endpoint | Descrição | Acesso |
|--------|----------|-----------|--------|
| GET | `/api/products` | Listar produtos com busca/filtros | Público |
| GET | `/api/products/{id}` | Detalhes do produto | Público |
| GET | `/api/products/slug/{slug}` | Produto por slug | Público |
| POST | `/api/products` | Criar produto (multipart) | ADMIN/EMPLOYEE |
| PUT | `/api/products/{id}` | Atualizar produto (multipart) | ADMIN/EMPLOYEE |
| DELETE | `/api/products/{id}` | Remover produto | ADMIN/EMPLOYEE |
| PATCH | `/api/products/{id}` | Atualização parcial (Map<String, Object>) | ADMIN/EMPLOYEE |
| PATCH | `/api/products/{id}/active` | Ativar/desativar produto | ADMIN/EMPLOYEE |
| PATCH | `/api/products/{id}/alert` | Ativar/desativar alerta | ADMIN/EMPLOYEE |
| POST | `/api/products/images` | Upload de imagens (multipart) | ADMIN/EMPLOYEE |

### Product Feed (`/api/products/feed`) - Público

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/products/feed/google-shopping` | XML RSS 2.0 para Google Shopping (cache 1h) |

### AI Content (`/api/products/ai`) - ADMIN/EMPLOYEE

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/products/ai/generate-content` | Gerar conteúdo para produto (descrições, SEO) |
| POST | `/api/products/{id}/ai-descriptions` | Gerar descrições para produto específico |
| POST | `/api/products/{id}/ai-background-removals` | Remover fundo de imagem do produto |

### Product Variants (`/api/products/{productId}/variants`) - ADMIN/EMPLOYEE

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/products/{productId}/variants` | Listar variantes do produto |
| POST | `/api/products/{productId}/variants` | Criar variante |
| PATCH | `/api/products/{productId}/variants/{variantId}` | Atualizar variante |
| DELETE | `/api/products/{productId}/variants/{variantId}` | Remover variante |

### Variants All (`/api/products/variants`) - Público

| Método | Endpoint | Descrição | Acesso |
|--------|----------|-----------|--------|
| GET | `/api/products/variants` | Listar variantes com filtros (q, categoryId, stockFilter) | Público |

> A busca textual (`q`) de variantes casa por **título, cor, tamanho e SKU**, de forma
> acento-insensível. Detalhes em `spec/home-highlights.md`.

### Home Highlights (`/api/home/highlights` e `/api/admin/home-highlights`)

| Método | Endpoint | Descrição | Acesso |
|--------|----------|-----------|--------|
| GET | `/api/home/highlights` | Destaques da Home, na ordem de exibição (só variantes ativas) | Público |
| GET | `/api/admin/home-highlights` | Destaques da Home (inclui variantes inativas) | ADMIN |
| PUT | `/api/admin/home-highlights` | Substitui a lista ordenada de destaques | ADMIN |
| GET | `/api/admin/home-highlights/candidates` | Variantes candidatas (q, page, size) | ADMIN |

> Curadoria do carrossel "Destaques do Ateliê" da vitrine. Especificação completa em
> `spec/home-highlights.md`.

### Categories (`/api/categories`) - Público (GET) / ADMIN (POST/PUT/DELETE)

| Método | Endpoint | Descrição | Acesso |
|--------|----------|-----------|--------|
| GET | `/api/categories` | Listar categorias | Público |
| GET | `/api/categories/{id}` | Detalhes da categoria | Público |
| GET | `/api/categories/slug/{slug}` | Categoria por slug | Público |
| POST | `/api/categories` | Criar categoria | ADMIN |
| PUT | `/api/categories/{id}` | Atualizar categoria | ADMIN |
| DELETE | `/api/categories/{id}` | Remover categoria | ADMIN |

### Catalog Reviews (`/api/catalog/reviews`) - Público (GET) / Authenticated (POST)

| Método | Endpoint | Descrição | Acesso |
|--------|----------|-----------|--------|
| GET | `/api/catalog/reviews` | Avaliações por produto (filtro productId) | Público |
| POST | `/api/catalog/reviews` | Criar avaliação | Authenticated |
| GET | `/api/catalog/reviews/my` | Minhas avaliações | Authenticated |
| GET | `/api/catalog/reviews/pending` | Produtos que usuário pode avaliar | Authenticated |
| POST | `/api/catalog/reviews/check` | Verificar se já avaliou | Authenticated |

### Admin Reviews (`/api/admin/reviews`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/reviews` | Listar todas as avaliações (com filtros) |
| POST | `/api/admin/reviews` | Responder avaliação |
| PATCH | `/api/admin/reviews/{id}` | Moderar avaliação |
| DELETE | `/api/admin/reviews/{id}` | Remover avaliação |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `ProductService` | CRUD de produtos, toggle active/alert, busca |
| `VariantService` | CRUD de variantes por produto, listagem com filtros |
| `CategoryService` | CRUD de categorias, busca por slug |
| `ReviewService` | CRUD de avaliações, moderação ADMIN |
| `ReviewAnalyticsService` | Métricas de avaliações por produto |
| `CatalogAIService` | Geração de conteúdo (descrições, SEO) e background removal |
| `ProductFeedService` | Geração de XML RSS 2.0 para Google Shopping |
| `ProductSpecification` | Busca tokenizada (accent-insensitive, plural-stripped) |

## Regras de Negócio

### 1. Produtos e Variantes

1. Cada produto tem pelo menos uma variante (size/color)
2. `isMain` da variante determina a imagem de capa
3. Cada variante tem: stock, price, SKU (único)
4. Mídia pertence a variantes via `product_media`
5. Preço é definido por variante (não por produto)
6. Produto pode ser ativado/desativado sem perder dados
7. Endpoint público `GET /api/products` retorna apenas produtos `active=true`. Dashboard administrativo usa `GET /api/dashboard/products` para visualizar e gerenciar todos (ativos e inativos). Produtos inativos não devem aparecer na loja, busca, sitemap nem Google Shopping Feed.

### 2. Busca (ProductSpecification)

1. Query é tokenizada (split por espaços)
2. Plural stripping aplicado em cada token
3. Accent-insensitive: busca "café" encontra "cafe"
4. AND entre tokens: "camiseta azul" = camiseta AND azul
5. OR entre campos: busca em title, color, size
6. Paginação com page/size

### 3. Categorias

1. Slug único por categoria
2. Categorias podem ter hierarquia (parentId)
3. Produto pode pertencer a múltiplas categorias

### 4. Avaliações (Reviews)

1. Apenas usuários que compraram podem avaliar (verified purchase)
2. Rating de 1 a 5 estrelas
3. Avaliações são públicas após criação
4. ADMIN pode moderar (approve/reject/delete)
5. ADMIN pode responder avaliações

### 5. IA

1. Geração de conteúdo baseada em nome e categoria do produto
2. Background removal processa imagem e retorna URL da nova imagem
3. Conteúdo gerado é sugestão, ADMIN revisa antes de publicar

### 6. Google Shopping Feed

1. Gera XML RSS 2.0 válido
2. Cache de 1 hora (evita sobrecarga)
3. HTML stripping via Jsoup (remove tags HTML do description)
4. Apenas produtos ativos inclusos no feed
5. `g:link` usa a URL pública canônica `{GOOGLE_SHOPPING_BASE_URL}/produto/{slugDaVariante}` — mesma rota do React Router (`/produto/:slug`), do sitemap.xml e do llms.txt (1 item por variante ativa)

## Frontend Components

### Store (Frontend)

- **ShopPage**: Listagem de produtos com busca e filtros
- **ProductPage**: Detalhes do produto (imagens, variantes, preço, frete, reviews)
- **CategoryPage**: Produtos por categoria
- **FilterSidebar**: Filtros por categoria, preço, tamanho, cor
- **ProductCard**: Card de produto na listagem
- **ShippingCalculator**: Cálculo de frete na página do produto
- **ProductPaymentBox**: Opções de pagamento na página do produto
- **Reviews section**: Avaliações e formulário de review

### Dashboard Admin

- **ProductForm**: Formulário completo de produto com VariantsManager e MediaGallery
- **ProductsPage**: Listagem de produtos com ações (edit, delete, toggle)
  - **Desktop**: tabela com rolagem horizontal mínima, clique na imagem abre a galeria e as
    linhas abrem a página de variantes do produto.
  - **Mobile (< 768px)**: cartões com miniatura fixa de 40×40 (`object-cover`), preço, número
    de variantes e saldos; sem rolagem lateral e sem duplicação de conteúdo para leitores de tela.
  - **Filtros**: busca por nome, filtro de estoque (todos/sem estoque/estoque baixo < 10) e
    ordenação por estoque (crescente/decrescente) aplicada no painel sobre os itens carregados.
  - **Paginação**: no desktop a rolagem infinita carrega a próxima página ao chegar ao fim da
    tabela; no mobile existe o botão "Carregar mais produtos" (mesma fonte de dados).
  - **Integridade**: produto com variante pai órfã é sinalizado como erro e o cartão passa a
    oferecer a ação "Corrigir" (leva à edição) em vez de abrir as variantes.
- **CategoriesPage**: CRUD de categorias

## Security Considerations

- Product CRUD (POST/PUT/DELETE) restrito a ADMIN/EMPLOYEE
- Category CRUD (POST/PUT/DELETE) restrito a ADMIN
- Reviews exigem autenticação para criação
- Proteção contra injeção na busca (ProductSpecification usa parâmetros)
- Upload de imagens validado (tipo MIME, tamanho)
- Feed público apenas com dados mínimos (sem preço de custo)

## Environment Variables

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `AI_API_KEY` | Chave da API de IA | Condicional |
| `AI_BACKGROUND_REMOVAL_ENABLED` | Habilitar background removal | Não |
| `PRODUCT_FEED_CACHE_TTL` | TTL do feed Google Shopping (segundos) | Não |
| `MAX_PRODUCT_IMAGES` | Máximo de imagens por produto | Não |

## Test DDT Scenarios

| Cenário | Pré-condição | Ação | Resultado Esperado |
|---------|-------------|------|-------------------|
| Criar produto com variantes | Autenticado ADMIN | POST /api/products (multipart) | 201 + produto com variantes |
| Busca accent-insensitive | Produto "Camiseta Azul" existe | GET /api/products?q=camiseta+azul | Retorna produto |
| Busca plural stripping | Produto "Camisetas" existe | GET /api/products?q=camiseta | Retorna produto |
| Avaliação sem compra | Usuário não comprou | POST /api/catalog/reviews | 403 Forbidden |
| Criar categoria ADMIN | Role EMPLOYEE | POST /api/categories | 403 Forbidden |
| Feed Google Shopping | Produtos ativos | GET /api/products/feed/google-shopping | XML RSS 2.0 válido |
| PATCH produto parcial | Produto existe | PATCH /api/products/{id} {"name":"novo"} | 200 + campo atualizado |

---

## Bloco para MASTER_INDEX.md

```markdown
### 🏷️ Product Catalog
- **Arquivo:** `docs/spec/catalog.md`
- **Domínio:** Catalog / Products
- **Descrição:** CRUD de produtos e variantes, categorias, avaliações, busca tokenizada, IA (conteúdo + background removal), Google Shopping Feed
```

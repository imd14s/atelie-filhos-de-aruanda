# 📝 Blog System - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Blog** gerencia conteúdo editorial com posts, categorias e comentários. Suporta rich text (HTML), vídeos incorporados (YouTube/Vimeo), moderação de comentários, agendamento de posts, geração de conteúdo por IA e integração com produtos (ProductCard em posts). A gestão é feita exclusivamente pelo ADMIN.

### Problemas Resolvidos

- Sem canal de conteúdo editorial para SEO e engajamento
- Dificuldade em gerenciar posts com rich text e vídeos
- Comentários sem moderação (spam)
- Posts publicados manualmente sem agendamento
- Criação de conteúdo lenta sem auxílio de IA
- Sem integração entre blog e catálogo de produtos

### Objetivos

1. CRUD de categorias de blog (ADMIN)
2. CRUD de posts com rich text, vídeo, imagem de capa
3. Agendamento de posts (publishedAt)
4. Comentários com moderação (PENDING → APPROVED/REJECTED)
5. Respostas a comentários via moderação
6. Geração de conteúdo e capa por IA
7. Exibição pública de posts com categorias e busca
8. Product Cards em posts (relacionar produtos)

## Arquitetura / Fluxo

```mermaid
sequenceDiagram
    participant D as Dashboard Admin
    participant B as Backend API
    participant AI as AI Service
    participant S as Store Frontend
    participant DB as Banco de Dados

    Note over D, B: Fluxo 1: Categorias (ADMIN)
    D->>B: POST /api/admin/blog/categories
    B->>DB: Cria categoria
    D->>B: GET /api/admin/blog/categories
    B-->>D: Lista de categorias

    Note over D, B: Fluxo 2: Posts (ADMIN)
    D->>B: POST /api/admin/blog/posts
    B->>DB: Cria post (cover_image_url, video_url, publishedAt)
    D->>B: PUT /api/admin/blog/posts/{id}
    B->>DB: Atualiza post
    D->>B: DELETE /api/admin/blog/posts/{id}
    B->>DB: Remove post

    Note over D, AI: Fluxo 3: IA
    D->>B: POST /api/admin/blog/ai/generate-content
    B->>AI: Gera conteúdo do post
    AI-->>B: Conteúdo gerado
    B-->>D: Sugestão de conteúdo

    D->>B: POST /api/admin/blog/ai/generate-cover
    B->>AI: Gera imagem de capa
    AI-->>B: URL da capa
    B-->>D: URL

    Note over D, B: Fluxo 4: Comentários (ADMIN)
    D->>B: GET /api/admin/blog/comments?status=PENDING
    B-->>D: Comentários pendentes
    D->>B: PATCH /api/admin/blog/comments/{id}
    B->>DB: Aprova/rejeita
    D->>B: POST /api/admin/blog/comments/{id}/replies
    B->>DB: Cria resposta do admin

    Note over S, B: Fluxo 5: Público
    S->>B: GET /api/blog/categories
    B-->>S: Categorias ativas
    S->>B: GET /api/blog/posts?categoryId=X
    B-->>S: Posts ativos (filtrados)
    S->>B: GET /api/blog/posts/{id}
    B-->>S: Detalhes do post
    S->>B: GET /api/blog/posts/slug/{slug}
    B-->>S: Post por slug

    Note over S, B: Fluxo 6: Comentários Públicos
    S->>B: GET /api/blog/posts/{postId}/comments
    B-->>S: Comentários aprovados
    S->>B: POST /api/blog/posts/{postId}/comments
    B->>DB: Cria comentário (PENDING)
    B-->>S: 201 Created
```

## Projetos Envolvidos

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | BlogPostService, BlogCategoryService, BlogCommentService, BlogAIService, BlogVideoService |
| **store (frontend)** | BlogListPage, BlogPostPage, BlogCard, BlogPostProductCard |
| **dashboard (admin)** | BlogPostsPage (BlogPostForm, RichTextEditor), BlogCategoriesPage, BlogCommentsPage, CreatableBlogCategorySelect |

## APIs REST

### Public Blog (`/api/blog`) - Público

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/blog/categories` | Listar categorias ativas |
| GET | `/api/blog/posts` | Listar posts ativos (filtro por categoryId) |
| GET | `/api/blog/posts/{id}` | Detalhes do post |
| GET | `/api/blog/posts/slug/{slug}` | Post por slug |

### Blog Comments (Public) (`/api/blog/posts/{postId}/comments`) - Público (GET) / Authenticated (POST)

| Método | Endpoint | Descrição | Acesso |
|--------|----------|-----------|--------|
| GET | `/api/blog/posts/{postId}/comments` | Comentários aprovados do post | Público |
| POST | `/api/blog/posts/{postId}/comments` | Criar comentário | Authenticated |

### Admin Blog Categories (`/api/admin/blog/categories`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/blog/categories` | Listar categorias |
| POST | `/api/admin/blog/categories` | Criar categoria |
| PUT | `/api/admin/blog/categories/{id}` | Atualizar categoria |
| DELETE | `/api/admin/blog/categories/{id}` | Remover categoria |

### Admin Blog Posts (`/api/admin/blog/posts`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/blog/posts` | Listar posts (todos, com filtros) |
| POST | `/api/admin/blog/posts` | Criar post (cover_image_url, video_url) |
| PUT | `/api/admin/blog/posts/{id}` | Atualizar post |
| DELETE | `/api/admin/blog/posts/{id}` | Remover post |

### Admin Blog Comments (`/api/admin/blog/comments`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/blog/comments` | Listar comentários (filtro por status) |
| PATCH | `/api/admin/blog/comments/{id}` | Moderar (approve/reject) |
| DELETE | `/api/admin/blog/comments/{id}` | Remover comentário |
| POST | `/api/admin/blog/comments/{id}/replies` | Responder comentário |

### Admin Blog AI (`/api/admin/blog/ai`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/admin/blog/ai/generate-content` | Gerar conteúdo do post |
| POST | `/api/admin/blog/ai/generate-cover` | Gerar imagem de capa |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `BlogPostService` | CRUD de posts, slug unique, publishedAt scheduling |
| `BlogCategoryService` | CRUD de categorias, displayOrder |
| `BlogCommentService` | CRUD de comentários, moderação (pending/approve/reject), replies |
| `BlogAIService` | Geração de conteúdo e imagem de capa |
| `BlogVideoService` | Validação e parsing de URLs de vídeo (YouTube, Vimeo) |

## Regras de Negócio

### 1. Posts

| Campo | Descrição |
|-------|-----------|
| `title` | Título do post |
| `slug` | URL amigável (único) |
| `content` | HTML (rich text) |
| `excerpt` | Resumo curto |
| `coverImageUrl` | URL da imagem de capa |
| `videoUrl` | URL do YouTube ou Vimeo |
| `categoryId` | Categoria do post |
| `authorId` | ID do autor (ADMIN) |
| `tags` | Array de tags |
| `publishedAt` | Data de agendamento (se null, não publicado) |
| `active` | Visível publicamente |

### 2. Slug

1. Slug é único (unique constraint no banco)
2. Gerado automaticamente a partir do título
3. Pode ser editado manualmente pelo ADMIN
4. Slug duplicado → erro 409

### 3. Publicação

1. Apenas posts com `active = true` aparecem no endpoint público
2. `publishedAt` define quando o post deve ser publicado
3. Se `publishedAt` é futuro, post não aparece até a data
4. Se `publishedAt` é null, post não aparece publicamente

### 4. Comentários

1. Comentários são criados como `PENDING` (aguardando moderação)
2. Apenas comentários `APPROVED` são exibidos publicamente
3. ADMIN pode approve, reject ou delete
4. ADMIN pode responder via POST /api/admin/blog/comments/{id}/replies
5. Respostas do admin aparecem como thread no post

### 5. Vídeos

1. URLs suportadas: YouTube (standard + short URLs), Vimeo
2. Validação de URL no servidor (não apenas iframe)
3. Embed gerado automaticamente a partir da URL
4. Vídeo exibido no post público

### 6. Categorias

1. Categoria tem: id, name, slug, displayOrder, active
2. Apenas categorias ativas aparecem no endpoint público
3. displayOrder define ordem de exibição

### 7. IA

1. Geração de conteúdo baseada em título e categoria
2. Geração de capa via IA (retorna URL)
3. Conteúdo gerado é sugestão (ADMIN revisa)

## Frontend Components

### Store (Frontend)

- **BlogListPage**: Lista de posts com filtro por categoria
- **BlogPostPage**: Post completo (rich text, vídeo, comments, ProductCards)
- **BlogCard**: Card do post na listagem
- **BlogPostProductCard**: Card de produto relacionado dentro do post

### Dashboard Admin

- **BlogPostsPage**: Lista de posts (active/inactive, agendados)
- **BlogPostForm**: Formulário com RichTextEditor, video URL field, cover image upload
- **BlogCategoriesPage**: CRUD de categorias
- **BlogCommentsPage**: Lista de comentários com moderação
- **CreatableBlogCategorySelect**: Select com criação inline de categoria

## Security Considerations

- CRUD de posts/categorias/comentários restrito a ADMIN
- Comentários requerem moderação (anti-spam)
- Validação de URL de vídeo no backend
- Proteção XSS: conteúdo HTML sanitizado (permite rich text mas bloqueia scripts)
- Rate limiting em criação de comentários

## Environment Variables

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `AI_API_KEY` | Chave API para IA | Condicional |
| `BLOG_POSTS_PER_PAGE` | Posts por página (paginação) | Não |

## Test DDT Scenarios

| Cenário | Pré-condição | Ação | Resultado Esperado |
|---------|-------------|------|-------------------|
| Criar post com slug | ADMIN autenticado | POST /api/admin/blog/posts | 201 + slug gerado |
| Slug duplicado | Post com mesmo slug existe | POST /api/admin/blog/posts | 409 Conflict |
| Post agendado futuro | publishedAt > now | GET /api/blog/posts (público) | Não aparece |
| Post agendado passado | publishedAt < now + active | GET /api/blog/posts (público) | Aparece |
| Comentário pendente | Acabou de criar | GET /api/blog/posts/{id}/comments | Não aparece |
| Comentário aprovado | ADMIN aprovou | GET /api/blog/posts/{id}/comments | Aparece |
| Comentário sem auth | Sem cookie | POST /api/blog/posts/{id}/comments | 401 Unauthorized |
| IA generate content | ADMIN autenticado | POST /api/admin/blog/ai/generate-content | 200 + conteúdo |
| Vídeo URL inválida | URL não suportada | POST /api/admin/blog/posts | 400 Bad Request |

---

## Bloco para MASTER_INDEX.md

```markdown
### 📝 Blog System
- **Arquivo:** `docs/spec/blog.md`
- **Domínio:** Content / Blog
- **Descrição:** Blog editorial com posts rich text, categorias, vídeos (YouTube/Vimeo), moderação de comentários, agendamento e geração por IA
```

## Carrossel de artigos na Home (2026-11-21)

O carrossel do blog na Home segue o mesmo padrão dos carrosséis de produtos: as setas ficam
ocultas no mobile (`max-sm:hidden`), a navegação por gesto usa `swipeDirection` e as bolhas
marcadoras aparecem abaixo da trilha (`PaginationDots`, `mt-5 sm:hidden`). Os artigos também
avançam sozinhos a cada cinco segundos, respeitando abas ocultas e transições em andamento.

### Garantia de Qualidade

| Cenário | Descrição |
|---------|-----------|
| B-C01 | Esconde as setas no mobile e mantém o swipe |
| B-C02 | Exibe uma bolha por artigo, com a ativa destacada |
| B-C03 | Gestos para a esquerda/direita trocam de artigo |
| B-C04 | Avança automaticamente a cada cinco segundos |
| B-C05 | Não avança quando a aba está oculta |
| B-C06 | Renderiza nenhum carrossel sem artigos |


# 🖼️ Outdoor da Loja - Visão Global

## Visão Geral e Objetivo de Negócio

O **Outdoor** é um carrossel promocional de largura total exibido **acima do Hero da Home**.
O administrador cadastra quantos banners quiser, com uma arte para **desktop (1920x600 px)** e
outra para **mobile (800x600 px)**, e escolhe para onde cada banner leva: uma **variante do
catálogo** (abre a página do produto) ou uma **URL personalizada** (blog, área interna ou site externo).

Antes da feature, a Home começava direto no Hero e não havia forma de destacar campanhas com
imagem própria e destino livre.

### Problemas resolvidos

- Campanhas visuais dependiam de alteração de código ou do Hero fixo.
- Não havia arte específica para celular, com recorte controlado pelo administrador.
- O destino só podia ser produto — não era possível levar ao blog ou a um link externo.
- Imagens de banner/blog recebiam a logo estampada pelo fluxo de produtos.

## Arquitetura / Fluxo

```mermaid
sequenceDiagram
    participant A as Admin (Dashboard)
    participant B as Backend API
    participant M as POST /api/media
    participant DB as Banco de Dados
    participant S as Store (Home)

    Note over A,M: Cadastro do banner
    A->>A: Seleciona arte e recorta (react-easy-crop)
    A->>M: Envia arte já recortada (sem logo)
    M-->>A: URL da mídia
    A->>B: POST /api/admin/outdoor/banners { imagens, destino }
    B->>DB: Grava outdoor_banners na próxima posição

    Note over A,B: Prévia e ordenação
    A->>B: GET /api/admin/outdoor/banners
    A->>B: PATCH /api/admin/outdoor/banners/reorder
    B->>DB: Reescreve posições 0..n-1

    Note over S,B: Vitrine
    S->>B: GET /api/home/outdoor
    B->>DB: Banners ordenados + variantes relacionadas
    B-->>S: linkUrl resolvido (/produto/{slug} ou URL livre)
    S->>S: Carrossel full-width acima do Hero
```

## Projetos Envolvidos no Monorepo

| Projeto | Responsabilidade |
|---------|------------------|
| `backend/` | Migration `V14`, domínio `outdoor`, regras de validação/ordenação e APIs pública/admin |
| `dashboard/` | Rota `/marketing/outdoor`, prévia interativa, popup com recorte e upload sem logo |
| `store/` | Serviço público, componente `OutdoorCarousel` e inserção antes de `<Hero />` |

## Modelo de Dados

Tabela `outdoor_banners` (migration `V14__create_outdoor_banners.sql`).

| Coluna | Tipo | Restrição | Descrição |
|--------|------|-----------|-----------|
| `id` | `uuid` | PK, default `gen_random_uuid()` | Identificador do banner |
| `title` | `varchar(255)` | NOT NULL | Nome interno do banner |
| `alt_text` | `varchar(255)` | opcional | Texto alternativo da imagem |
| `image_desktop_url` | `varchar(512)` | NOT NULL | Arte 1920x600 salva sem logo |
| `image_mobile_url` | `varchar(512)` | NOT NULL | Arte 800x600 salva sem logo |
| `link_type` | `varchar(20)` | NOT NULL | `VARIANT` ou `CUSTOM_URL` |
| `variant_id` | `uuid` | FK → `product_variants(id)` ON DELETE SET NULL | Variante de destino |
| `custom_url` | `varchar(2048)` | opcional | URL interna (`/...`) ou externa (`http(s)://...`) |
| `position` | `integer` | NOT NULL | Ordem de exibição (0 = primeiro) |
| `created_at` / `updated_at` | `timestamptz` | NOT NULL, default `now()` | Auditoria |

**Decisões:** tabela dedicada (não toca produtos/cupons), sem flag ativa e sem limite de quantidade.
Variante removida vira `variant_id = NULL`: o banner some da vitrine, mas continua no painel para correção.

## APIs REST

| Método | Rota | Acesso | Descrição |
|--------|------|--------|-----------|
| GET | `/api/home/outdoor` | público | Banners visíveis, com link resolvido |
| GET | `/api/admin/outdoor/banners` | ADMIN/EMPLOYEE | Todos os banners, inclusive com variante inválida |
| GET | `/api/admin/outdoor/banners/candidates?q=&page=&size=` | ADMIN/EMPLOYEE | Variantes para escolha do destino |
| POST | `/api/admin/outdoor/banners` | ADMIN/EMPLOYEE | Cria banner (201) |
| PUT | `/api/admin/outdoor/banners/{id}` | ADMIN/EMPLOYEE | Edita banner (posição preservada) |
| DELETE | `/api/admin/outdoor/banners/{id}` | ADMIN/EMPLOYEE | Exclui e fecha as posições (204) |
| PATCH | `/api/admin/outdoor/banners/reorder` | ADMIN/EMPLOYEE | Persiste a ordem informada |

Exemplo de criação:

```json
{
  "title": "Campanha de Velas",
  "altText": "Velas artesanais do Ateliê",
  "imageDesktopUrl": "/api/local-media/outdoor-desktop.jpg",
  "imageMobileUrl": "/api/local-media/outdoor-mobile.jpg",
  "linkType": "CUSTOM_URL",
  "variantId": null,
  "customUrl": "/blog/velas"
}
```

Resposta:

```json
{
  "id": "74da500f-d45f-4df6-b66f-3080394cf92b",
  "title": "Campanha de Velas",
  "altText": "Velas artesanais do Ateliê",
  "imageDesktopUrl": "/api/local-media/outdoor-desktop.jpg",
  "imageMobileUrl": "/api/local-media/outdoor-mobile.jpg",
  "linkType": "CUSTOM_URL",
  "linkUrl": "/blog/velas",
  "externalLink": false,
  "position": 0
}
```

## Regras de Negócio

1. Sem banners salvos, o carrossel **não aparece** na Home.
2. Não há limite máximo de banners.
3. Setas laterais aparecem somente com 2 ou mais banners.
4. `VARIANT`: link final `/produto/{slug}`; banners com variante inativa/removida são ocultados na vitrine.
5. `CUSTOM_URL`: só aceita `/...`, `http://...` ou `https://...`; todo destino (interno ou externo) abre na **mesma aba**, sem `target="_blank"`.
6. O painel permite reordenar por **setas** e por **arrastar-e-soltar**.
7. Artes são enviadas por `POST /api/media` (sem logo). `POST /api/products/images` continua estampando a logo em produtos/variantes.
8. Imagens inline do blog usam o modo `plain` do `RichTextEditor`; os demais contextos mantêm o modo `branded` padrão.

## Qualidade

- Backend: `OutdoorBannerServiceDDTTest` (17 casos) e `OutdoorBannerControllerIntegrationTest` (9 casos).
- Dashboard: utilitários de formulário, popup (upload sem logo) e página (prévia/setas/lixeira/ordem).
- Store: serviço público, carrossel responsivo e Home integrada.

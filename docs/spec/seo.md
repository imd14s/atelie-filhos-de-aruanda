# 🔍 SEO & Structured Data - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **SEO & Structured Data** gerencia a otimização para mecanismos de busca através de meta tags gerenciadas por React Helmet Async, dados estruturados JSON-LD (Organization, Product, Article, BreadcrumbList, FAQPage), feed Google Shopping (XML RSS 2.0), sitemap automático, tracking de Web Vitals para GA4 e integração com Google Ads e Customer Reviews. O consentimento de cookies (LGPD) controla a ativação de scripts de tracking.

### Problemas Resolvidos

- Meta tags inconsistentes entre páginas
- Sem dados estruturados (rich snippets) no Google
- Performance não monitorada (Web Vitals)
- Scripts de tracking carregados sem consentimento (LGPD)
- Conteúdo duplicado sem canonical URLs
- Sem feed para Google Shopping
- UTM parameters não capturados para análise de campanhas

### Objetivos

1. Meta tags dinâmicas por página (title, description, OG, Twitter Cards)
2. JSON-LD estruturado (Organization, Product, Article, BreadcrumbList, FAQPage)
3. Google Shopping Feed (XML RSS 2.0, cache 1h)
4. Sitemap automático via SSR (produtos, categorias, blog, páginas estáticas)
5. llms.txt conforme spec llmstxt.org (H1 + blockquote + H2 file lists + ## Optional)
6. robots.txt dinâmico via SSR (Allow/Disallow + AI crawlers + Sitemap:)
5. Web Vitals tracking (LCP, CLS, FID) para GA4
6. Google Analytics 4 + Google Ads (gtag.ts)
7. Cookie consent (LGPD) bloqueando GA/Ads até consentimento
8. Google Customer Reviews — badge SEM gate de consentimento (exibição pública de reputação) + opt-in de pesquisa COM gate de consentimento de marketing (envia e-mail do cliente ao Google)
9. UTM parameter capture
10. Canonical URLs

## Arquitetura / Fluxo

```mermaid
sequenceDiagram
    participant U as Usuário
    participant F as Store Frontend
    participant B as Backend API
    participant G as Google
    participant DB as Banco de Dados

    Note over U, F: Fluxo 1: Meta Tags
    U->>F: Navega para /produto/camiseta-azul
    F->>F: SEO.tsx lê props da página
    F->>F: React Helmet Async atualiza <head>
    F-->>U: Página com title, description, OG tags

    Note over U, F: Fluxo 2: Structured Data
    F->>F: SiteStructuredData.tsx gera JSON-LD
    F-->>U: <script type="application/ld+json">
    Note over F: Organization (site), Product (produto), Article (blog), BreadcrumbList

    Note over U, F: Fluxo 3: Cookie Consent
    U->>F: Aceita cookies
    F->>F: cookieConsent.ts salva consentimento
    F->>F: Carrega GA4 e Google Ads
    F->>G: Pageview para GA4

    Note over U, F: Fluxo 4: Web Vitals
    F->>F: web-vitals library mede LCP, CLS, FID
    F->>G: Envia métricas para GA4

    Note over U, F: Fluxo 5: UTM
    U->>F: /produto?utm_source=google&utm_campaign=sale
    F->>F: utm.ts captura parâmetros
    F->>F: Armazena em cookie/session

    Note over B: Fluxo 6: Google Shopping Feed
    B->>DB: Busca produtos ativos
    B->>B: Gera XML RSS 2.0 (Jsoup HTML stripping)
    B->>B: Cache por 1h
    B-->>G: XML servido em /api/products/feed/google-shopping

    Note over F: Fluxo 7: Discovery Files (SSR)
    F->>F: api/sitemap.xml.ts chama generate-sitemap.ts
    F->>B: GET /api/products, /api/categories, /api/blog/posts
    B-->>F: Dados em JSON
    F->>F: Monta XML e serve em /sitemap.xml
    Note over F: /robots.txt servido por api/robots.txt.ts
    Note over F: /llms.txt servido por api/llms.txt.ts (spec llmstxt.org)
    Note over F: /manifest.json servido como arquivo estático (public/manifest.json)
```

## Projetos Envolvidos

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | ProductFeedService (Google Shopping XML) |
| **store (frontend)** | SEO.tsx, SiteStructuredData.tsx, gtag.ts, cookieConsent.ts, utm.ts, webVitals.ts |
| **store (SSR api/)** | api/sitemap.xml.ts, api/robots.txt.ts, api/llms.txt.ts (discovery files via serverless functions) |
| **store (PWA)** | public/manifest.json (ícones, id, display standalone) |

## APIs REST

### Google Shopping Feed - Público

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/products/feed/google-shopping` | XML RSS 2.0 para Google Shopping (cache 1h) |

## Components

### Frontend SEO Components

| Component | Descrição |
|-----------|-----------|
| `SEO.tsx` | Meta tags manager (title, description, canonical, OG, Twitter Cards) usando React Helmet Async |
| `SiteStructuredData.tsx` | JSON-LD structured data (Organization, Product, Article, BreadcrumbList, FAQPage) |

### Tracking & Analytics

| Module | Descrição |
|--------|-----------|
| `gtag.ts` | Google Analytics 4 + Google Ads (gtag.js) |
| `cookieConsent.ts` | LGPD cookie consent management (bloqueia GA/Ads até consentimento) |
| `utm.ts` | UTM parameter capture (utm_source, utm_medium, utm_campaign, utm_term, utm_content) |
| `webVitals.ts` | Web Vitals tracking (LCP, CLS, FID) via web-vitals library, enviado para GA4 |

### Discovery Files (SSR)

| Endpoint | Serverless function | Geração | Conteúdo |
|----------|-------------------|---------|----------|
| `/sitemap.xml` | `api/sitemap.xml.ts` | `scripts/generate-sitemap.ts` | XML sitemap (produtos, categorias, blog, páginas estáticas) conforme sitemaps.org |
| `/llms.txt` | `api/llms.txt.ts` | `scripts/generate-llms.ts` | Markdown conforme llmstxt.org (H1 + blockquote + H2 file lists + ## Optional) |
| `/robots.txt` | `api/robots.txt.ts` | inline | Texto plano (User-agent, Allow/Disallow, Sitemap: URL) |
| `/manifest.json` | estático (`public/manifest.json`) | — | PWA manifest (name, icons, display, theme_color) |

### Prebuild Scripts

| Script | Saída (fora da Vercel) | Finalidade |
|--------|------------------------|------------|
| `tsx scripts/generate-sitemap.ts` | `public/sitemap.xml` | Sitemap estático para Docker/Nginx |
| `tsx scripts/generate-llms.ts` | `public/llms.txt` | llms.txt estático para Docker/Nginx |

## Structured Data (JSON-LD)

### Organization

Todos os valores (nome, site, logo, redes, telefone) vêm de **Configurações › Empresa** via
`/api/config/public/company` (`useCompany()`); `store/src/config/company.ts` guarda só os padrões
usados enquanto a empresa não é preenchida. Exemplo:

```json
{
  "@context": "https://schema.org",
  "@type": "Organization",
  "name": "Ateliê Filhos de Aruanda",
  "url": "https://ateliefilhosdearuanda.com.br",
  "logo": "https://.../logo.png",
  "sameAs": ["https://instagram.com/...", "https://facebook.com/..."],
  "contactPoint": {
    "@type": "ContactPoint",
    "telephone": "+55...",
    "contactType": "customer service"
  }
}
```

### Product
```json
{
  "@context": "https://schema.org",
  "@type": "Product",
  "name": "Camiseta Azul",
  "description": "Camiseta 100% algodão",
  "image": "https://.../image.jpg",
  "offers": {
    "@type": "Offer",
    "price": "89.90",
    "priceCurrency": "BRL",
    "availability": "https://schema.org/InStock"
  },
  "brand": { "@type": "Brand", "name": "Filhos de Aruanda" },
  "sku": "CAM-AZUL-P"
}
```

### Article (Blog)
```json
{
  "@context": "https://schema.org",
  "@type": "Article",
  "headline": "Título do Post",
  "description": "Resumo do post",
  "image": "https://.../capa.jpg",
  "datePublished": "2026-04-01",
  "dateModified": "2026-04-05",
  "author": {
    "@type": "Person",
    "name": "Nome do Autor"
  }
}
```

### BreadcrumbList
```json
{
  "@context": "https://schema.org",
  "@type": "BreadcrumbList",
  "itemListElement": [
    { "@type": "ListItem", "position": 1, "name": "Home", "item": "https://..." },
    { "@type": "ListItem", "position": 2, "name": "Categoria", "item": "https://..." },
    { "@type": "ListItem", "position": 3, "name": "Produto", "item": "https://..." }
  ]
}
```

## Regras de Negócio

### 1. Meta Tags (SEO.tsx)

1. Cada página define title e description únicos
2. Canonical URL previne conteúdo duplicado
3. Open Graph tags (og:title, og:description, og:image, og:url)
4. Twitter Cards (twitter:card, twitter:title, twitter:description, twitter:image)
5. Meta tags renderizadas no servidor via React Helmet Async

### 2. Structured Data (SiteStructuredData.tsx)

1. JSON-LD válido (validado antes de renderizar)
2. Organization schema em todas as páginas
3. Product schema na página do produto
4. Article schema na página do blog
5. BreadcrumbList automático baseado em navegação
6. FAQPage schema na página de FAQ

### 3. Google Shopping Feed

1. Gera XML RSS 2.0 válido para Google Merchant Center
2. Cache de 1 hora (evita sobrecarga)
3. HTML stripping via Jsoup (remove tags HTML do description)
4. Apenas produtos ativos inclusos
5. Inclui: id, title, description, link, image, price, availability, brand, GTIN/SKU
6. `g:link` = `{site}/produto/{slugDaVariante}` (URL canônica da loja, igual ao sitemap). `{site}` é o site de
   **Configurações › Empresa**; vazio usa `GOOGLE_SHOPPING_BASE_URL`
7. Título do canal e `g:brand` = nome da empresa (fantasia → razão social); vazio usa `app.google-shopping.feed.store-name/brand` (ver `company-profile.md`)

### 4. Cookie Consent (LGPD)

1. Scripts GA4 e Google Ads só carregam após consentimento
2. Consentimento gerenciado via cookieConsent.ts
3. Estado salvo em localStorage/cookie
4. Usuário pode revogar consentimento a qualquer momento
5. Banner de consentimento mostrado até decisão do usuário

### 5. Web Vitals (web-vitals)

| Métrica | Descrição |
|---------|-----------|
| LCP | Largest Contentful Paint (carregamento) |
| CLS | Cumulative Layout Shift (estabilidade visual) |
| FID | First Input Delay (interatividade) |

1. Medidas coletadas via web-vitals library
2. Enviadas como eventos custom para GA4
3. Permite monitoramento de performance real (RUM)

### 6. UTM Parameters

1. Capturados via utm.ts no carregamento da página
2. Armazenados em cookie para persistir durante a sessão
3. Enviados para GA4 como parâmetros de campanha
4. Preservados durante navegação

### 7. Discovery Files (Sitemap, robots.txt, llms.txt, manifest.json)

1. **Sitemap** (`/sitemap.xml`): gerado via SSR por `api/sitemap.xml.ts` → `scripts/generate-sitemap.ts`. Inclui produtos ativos, categorias, blog posts, páginas estáticas e planos de assinatura. Fora da Vercel, gerado em build via `public/sitemap.xml`.
2. **robots.txt** (`/robots.txt`): servido via SSR por `api/robots.txt.ts`. Bloqueia `/admin`, `/perfil`, `/carrinho`, `/checkout`, `/redefinir-senha`, `/cancelar-inscricao`, `/verificar-newsletter`, `/unsubscribe`. Permite AI crawlers (GPTBot, ClaudeBot, CCBot, PerplexityBot, Google-Extended). Referencia `Sitemap:`.
3. **llms.txt** (`/llms.txt`): servido via SSR por `api/llms.txt.ts` → `scripts/generate-llms.ts`. Conforme spec llmstxt.org: H1 obrigatório, blockquote com resumo, H2 sections com links no formato `[Título](URL): descrição`, seção `## Optional`. Fora da Vercel, gerado em build via `public/llms.txt`.
4. **manifest.json** (`/manifest.json`): servido como arquivo estático. Contém `id`, `name`, `short_name`, `icons` (4 tamanhos dedicados), `start_url`, `display`, `theme_color`, `background_color`. Referenciado por `<link rel="manifest">` no `index.html`.

## Frontend Components

### Store (Frontend)

- **SEO.tsx**: Componente de meta tags (React Helmet Async)
- **SiteStructuredData.tsx**: Componente de JSON-LD estruturado
- **gtag.ts**: Módulo de tracking GA4 + Google Ads
- **cookieConsent.ts**: Gerenciamento de consentimento LGPD
- **utm.ts**: Captura de UTM parameters
- **webVitals.ts**: Medição e report de Web Vitals
- **api/sitemap.xml.ts**: Serverless function para /sitemap.xml (delega para scripts/generate-sitemap.ts)
- **api/robots.txt.ts**: Serverless function para /robots.txt (inline)
- **api/llms.txt.ts**: Serverless function para /llms.txt (delega para scripts/generate-llms.ts)

## Security Considerations

- Cookie consent required antes de carregar scripts de tracking (GA4/Ads)
- Exceção decidida (2026-10-06): o badge Google Customer Reviews (`merchantwidget.js`) carrega SEM consentimento — é exibição pública de reputação, sem coleta de dado pessoal do visitante. Consequência declarada na Política de Cookies: o script define cookies Google (NID 6m, CONSENT 2 anos, OGPC sessão) mesmo para quem recusou o banner.
- O opt-in da pesquisa Google Customer Reviews (página de confirmação do pedido) EXIGE consentimento de marketing — compartilha e-mail, order_id, país e data estimada de entrega com o Google.
- Structured data deve ser JSON-LD válido (evita erros no Google Search Console)
- Google Shopping Feed: apenas dados públicos (sem preço de custo)
- UTM parameters sanitizados antes de armazenar
- gtag.js carregado de forma assíncrona (não bloqueia renderização)

## Environment Variables

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `NEXT_PUBLIC_GA_MEASUREMENT_ID` | GA4 Measurement ID | Sim |
| `NEXT_PUBLIC_GOOGLE_ADS_ID` | Google Ads Conversion ID | Condicional |
| `NEXT_PUBLIC_GOOGLE_CUSTOMER_REVIEWS_ID` | Google Customer Reviews ID | Condicional |
| `NEXT_PUBLIC_SITE_URL` | URL canônica do site | Sim |
| `NEXT_PUBLIC_GOOGLE_MERCHANT_ID` | Google Merchant Center ID | Condicional |

## Test DDT Scenarios

| Cenário | Pré-condição | Ação | Resultado Esperado |
|---------|-------------|------|-------------------|
| Meta tags na página do produto | Produto existe | Renderizar ProductPage | <title> correto, OG tags, canonical |
| JSON-LD Organization | Qualquer página | Renderizar SiteStructuredData | JSON-LD válido com Organization |
| JSON-LD Product | Página de produto | Renderizar SiteStructuredData | JSON-LD com Product + Offer |
| Cookie consent aceito | Usuário aceita | Aceitar cookies | GA4 carrega, pageview enviado |
| Cookie consent recusado | Usuário recusa | Recusar cookies | GA4 não carrega, mas o badge Google Customer Reviews continua carregando |
| Google Shopping Feed | Produtos ativos | GET /api/products/feed/google-shopping | XML RSS 2.0 válido |
| Canonical URL em blog | Post com slug | Renderizar BlogPostPage | <link rel="canonical"> correto |
| UTM capture | URL com utm_source | Navegar para página | UTM armazenado em cookie |
| llms.txt spec compliance | Servidor rodando | GET /llms.txt | Linha 1 começa com "# "; contém blockquote; possui H2 sections com links no formato [texto](URL) |
| robots.txt AI crawlers | Servidor rodando | GET /robots.txt | Contém User-agent para GPTBot, ClaudeBot, Google-Extended |
| manifest.json icons | Servidor rodando | GET /manifest.json | icons[].src distintos por tamanho (logo-144/152/192/512.png) |

---

## Bloco para MASTER_INDEX.md

```markdown
### 🔍 SEO & Structured Data
- **Arquivo:** `docs/spec/seo.md`
- **Domínio:** Marketing / SEO
- **Descrição:** Meta tags (React Helmet Async), JSON-LD estruturado, Google Shopping Feed, discovery files SSR (sitemap.xml, robots.txt, llms.txt), PWA manifest.json, Web Vitals, GA4, Google Ads, LGPD cookie consent e UTM tracking
```

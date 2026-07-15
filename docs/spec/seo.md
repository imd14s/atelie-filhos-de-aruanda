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
4. Sitemap automático (produtos, categorias, blog, páginas estáticas)
5. Web Vitals tracking (LCP, CLS, FID) para GA4
6. Google Analytics 4 + Google Ads (gtag.ts)
7. Cookie consent (LGPD) bloqueando GA/Ads até consentimento
8. Google Customer Reviews badge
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

    Note over F, B: Fluxo 7: Sitemap
    B->>DB: Produtos, categorias, posts
    B-->>F: XML sitemap
```

## Projetos Envolvidos

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | ProductFeedService (Google Shopping XML), sitemap generation |
| **store (frontend)** | SEO.tsx, SiteStructuredData.tsx, gtag.ts, cookieConsent.ts, utm.ts, webVitals.ts |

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

## Structured Data (JSON-LD)

### Organization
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

### 7. Sitemap

1. Gerado automaticamente a partir de dados do banco
2. Inclui: produtos ativos, categorias, blog posts, páginas estáticas
3. Atualizado periodicamente

## Frontend Components

### Store (Frontend)

- **SEO.tsx**: Componente de meta tags (React Helmet Async)
- **SiteStructuredData.tsx**: Componente de JSON-LD estruturado
- **gtag.ts**: Módulo de tracking GA4 + Google Ads
- **cookieConsent.ts**: Gerenciamento de consentimento LGPD
- **utm.ts**: Captura de UTM parameters
- **webVitals.ts**: Medição e report de Web Vitals

## Security Considerations

- Cookie consent required antes de carregar scripts de tracking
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
| Cookie consent recusado | Usuário recusa | Recusar cookies | GA4 não carrega |
| Google Shopping Feed | Produtos ativos | GET /api/products/feed/google-shopping | XML RSS 2.0 válido |
| Canonical URL em blog | Post com slug | Renderizar BlogPostPage | <link rel="canonical"> correto |
| UTM capture | URL com utm_source | Navegar para página | UTM armazenado em cookie |

---

## Bloco para MASTER_INDEX.md

```markdown
### 🔍 SEO & Structured Data
- **Arquivo:** `docs/spec/seo.md`
- **Domínio:** Marketing / SEO
- **Descrição:** Meta tags (React Helmet Async), JSON-LD estruturado, Google Shopping Feed, sitemap, Web Vitals, GA4, Google Ads, LGPD cookie consent e UTM tracking
```

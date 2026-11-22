# Store — Promoções da Home

## Objetivo Técnico

Consumir as APIs públicas de promoções e exibir um carrossel por promoção na Home (logo abaixo de
"Destaques do Ateliê"), além das páginas públicas em grade `/destaques`, `/promocao` e
`/promocao/:slug`.

## Localização

| Artefato | Caminho |
|----------|---------|
| Serviço | `src/services/promotionService.ts` |
| Testes do serviço | `src/services/promotionService.test.ts` |
| Página de destaques | `src/pages/HighlightsPage.tsx` |
| Página de promoção | `src/pages/PromotionPage.tsx` |
| Testes das páginas | `src/pages/PromotionPages.test.tsx` |
| Componente compartilhado | `src/components/PromotionCollection.tsx` |
| Home | `src/pages/Home.tsx` |
| Testes da Home | `src/pages/Home.test.tsx` |
| Rotas | `src/App.tsx` |
| Sitemap | `api/_lib/generate-sitemap.ts` |

## Tecnologias

React 18, TypeScript, React Router (lazy loading), Axios, Tailwind CSS, Jest + Testing Library.

## Contrato de Tipos

| Tipo | Campos principais |
|------|-------------------|
| `RawPromotion` | `id`, `name`, `slug`, `position`, `items: RawHomeHighlight[]` |
| `HomePromotion` | `id`, `name`, `slug`, `position`, `products: Product[]` |

Cada item bruto é uma **variante**, convertida com `normalizeHighlight` do `productService` — o mesmo
adaptador dos destaques da Home —, preservando `productId` para navegação e aplicando título/preço/imagem
da variante.

## Serviço (`promotionService`)

| Método | Chamada | Comportamento |
|--------|---------|---------------|
| `getPromotions()` | `GET /home/promotions` | Normaliza os itens; resposta inválida vira `[]` |
| `getPromotionBySlug(slug)` | `GET /home/promotions/{slug}` | 404 é tratado como `null` (sem erro na UI) |

Ambas as chamadas usam `TENANT_HEADER` e o prefixo `/home/promotions`, adicionado à lista de
endpoints públicos em `src/services/api.ts` (o cliente não anexa token a essas rotas).

## Home

- Carrega as promoções em `useEffect` independente dos posts e dos destaques.
- O título "Destaques do Ateliê" agora é um `<Link to="/destaques">` (`data-testid="highlights-title"`).
- Para cada promoção visível é gerado um `<section data-testid="promotion-section-{slug}">` com
  `<Link to="/promocao/{slug}">` e o mesmo `Carousel` dos destaques
  (`data-testid="promotion-title-{slug}"`).
- Abaixo do carrossel, cada promoção tem um botão **“Ver todos”**
  (`data-testid="promotion-view-all-{slug}"`) que navega para `/promocao/{slug}`, onde todas as
  variantes da curadoria aparecem na grade pública.
- As seções renderizadas alternam o fundo automaticamente: destaques `bg-white`, promoção
  `bg-[var(--branco-off-white)]`, próxima promoção `bg-white`, blog `bg-[var(--branco-off-white)]`.
  A alternância considera apenas as seções efetivamente exibidas, então a primeira promoção assume
  `bg-white` se não houver destaques.
- Enquanto carrega, ou se não houver promoções, nenhum carrossel extra é renderizado — promoções
  removidas/vazias nunca aparecem.

## Páginas Públicas

`PromotionCollection` centraliza breadcrumb, SEO, estados de carregamento/vazio e a grade de
`ProductCard` — o mesmo layout de `/loja-de-artigos-religiosos` (`grid grid-cols-2 lg:grid-cols-4
gap-3 sm:gap-6`). O `Carousel` continua restrito à Home.

| Rota | Página | Fonte |
|------|--------|-------|
| `/destaques` | `HighlightsPage` | `productService.getHomeHighlights()` |
| `/promocao` | `PromotionsIndexPage` | `promotionService.getPromotions()` |
| `/promocao/:slug` | `PromotionPage` | `promotionService.getPromotionBySlug(slug)` |

`PromotionPage` usa `useParams`, trata promoção inexistente com o estado `promotion-not-found` e
`noIndex` nas meta tags. `PromotionsIndexPage` chama `getPromotions()`, achata as variantes na ordem da
curadoria e remove duplicatas por `parentVariantId`. O `Breadcrumbs` ganhou os rótulos amigáveis
`destaques` e `promocao`.

## SEO

- `SEO` com título/descrição próprios e URL canônica estática/dinâmica.
- `api/_lib/generate-sitemap.ts`: inclui `/destaques`, `/promocao` e uma entrada `/promocao/{slug}` por promoção
  devolvida por `GET /api/home/promotions` (`fetchJson` já tolera falha silenciosa).

## Garantia de Qualidade

- `promotionService.test.ts` (S01–S04): normalização, endpoint usado, resposta vazia/inválida e 404.
- `PromotionPages.test.tsx` (P01–P05): destaques, página da promoção, estado "não encontrada",
  vitrine `/promocao` com dedupe e estado vazio. Os cards são mockados e a suíte trava o uso da grade
  (`product-grid`, duas/quatro colunas) e a ausência do carrossel.
- `Home.test.tsx` (H05–H12): carrosséis na ordem, títulos linkados, ausência de promoções
  removidas/vazias, botão “Ver todos” depois do carrossel, navegação para a página da promoção e
  alternância dinâmica dos fundos (com e sem destaques).

Comando: `npm test -- --runInBand` (75 suítes, 542 testes) + `npm run typecheck` + `npm run lint`.

## Variáveis de Ambiente

Nenhuma variável específica; utiliza `VITE_API_URL` já existente em `src/config/env`.

## Carrosséis de promoção (2026-11-21)

Os carrosséis de promoção na Home compartilham `Carousel.tsx` com os destaques. Portanto, além do
swipe e das bolhas no mobile, recebem avanço automático de cinco segundos com pausa em aba oculta e
timer de segurança de 550 ms para liberar a navegação caso `transitionend` não dispare.


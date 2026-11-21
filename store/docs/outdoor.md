# Store - Outdoor da Home

## Objetivo Técnico

Buscar os banners cadastrados pelo administrador e exibir um carrossel de largura total acima do
Hero, com arte desktop/mobile e destino resolvido pelo backend.

## Localização

| Arquivo | Função |
|---------|--------|
| `src/components/OutdoorCarousel.tsx` | Carrossel full-width, setas laterais e `<picture>` responsivo |
| `src/pages/Home.tsx` | Carrega os banners e renderiza o outdoor antes de `<Hero />` |
| `src/services/marketingService.ts` | Método `getOutdoorBanners()` → `GET /home/outdoor` |
| `src/types/marketing.ts` | Interface `OutdoorBanner` |
| `src/services/api.ts` | `/home/outdoor` incluído em `PUBLIC_ENDPOINTS` |

## Tecnologias

React 18, TypeScript, Tailwind CSS v4, Axios, Lucide, Jest + Testing Library.

## Contrato de Props

| Nome | Tipo | Obrigatório | Descrição |
|------|------|-------------|-----------|
| `banners` | `OutdoorBanner[]` | sim | Banners na ordem de exibição; lista vazia não renderiza nada |

## Comportamento

- Sem banners: componente retorna `null` (a Home não mostra o espaço do outdoor).
- 1 banner: sem setas, sem indicadores.
- 2+ banners: setas laterais circulares e indicadores clicáveis.
- `<source media="(max-width: 767px)">` usa a arte mobile; abaixo disso, a proporção é 4:3
  (800x600). No desktop, a proporção é 1920/600.
- Todo destino, interno ou externo (`externalLink`), abre na mesma aba; o carrossel não usa `target="_blank"`.

## Garantia de Qualidade

- `marketingService.outdoor.test.ts`: normalização da resposta, lista vazia e tolerância a falha.
- `OutdoorCarousel.test.tsx`: ausência com lista vazia, setas escondidas com 1 banner, navegação,
  arte mobile e DDT de navegação na mesma aba para links internos e externos.
- `Home.test.tsx` existente continua verde com a nova chamada pública.

Comandos: `npm run typecheck`, `npm run lint`, `npx jest OutdoorCarousel marketingService.outdoor Home --runInBand`.

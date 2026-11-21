# Store — Vitrine "Destaques do Ateliê"

## Objetivo Técnico

A página inicial da loja exibe o carrossel **"Destaques do Ateliê"** com os produtos **curados pelo
administrador** no dashboard. Antes, o carrossel mostrava apenas os 8 primeiros produtos da listagem
geral (sem nenhum controle pelo admin).

## Localização

- Página: `store/src/pages/Home.tsx`
- Serviço: `store/src/services/productService.ts` (`getHomeHighlights` + `normalizeHighlight`)
- Teste: `store/src/pages/Home.test.tsx`
- Componente do carrossel: `store/src/components/Carousel.tsx` (inalterado)

## Tecnologias e Bibliotecas

- React 18 + TypeScript
- `axios` via `src/services/api.ts` (base `${VITE_API_URL}/api`, header `X-Tenant-ID`)
- Nenhuma dependência nova

## Especificação de UI

| Elemento | Comportamento |
|----------|---------------|
| Seção "Destaques do Ateliê" | Renderizada **somente** quando existem destaques marcados (ou enquanto carrega) |
| Carrossel | Recebe os destaques já na ordem definida pelo admin (`Carousel` não muda) |
| Item do carrossel | Pseudo-produto com os dados da **variante** destacada (título, slug, preço, foto, cor, tamanho) |
| Navegação | `product.parentVariantId` = id da variante e `product.slug` = slug da variante → leva ao detalhe correto |

### Mapeamento da resposta (`normalizeHighlight`)

| Campo da API | Campo do `Product` da loja |
|--------------|----------------------------|
| `productId` | `id` (produto pai, preservado para navegação) |
| `title` | `name` / `title` |
| `slug` | `slug` |
| `variantId` | `parentVariantId` e `variants[0].id` |
| `price` / `originalPrice` | `price` / `originalPrice` |
| `imageUrl` / `images` / `media` | `imageUrl` / `images` / `media` |
| `stock` | `stock` |
| `color` / `size` / `sku` | `variants[0]` |

## Contrato de API

| Método | Endpoint | Acesso | Retorno |
|--------|----------|--------|---------|
| GET | `/home/highlights` | público | `HomeHighlight[]` na ordem de exibição |

Tipos: `RawHomeHighlight` em `src/services/productService.ts`.

## Garantia de Qualidade

| Cenário | Descrição |
|---------|-----------|
| H01 | Exibe os destaques na ordem definida pelo administrador |
| H02 | Oculta a seção de destaques quando nenhum produto foi marcado |
| H03 | Cada destaque navega pelo slug da variante destacada |

## Credenciais e Variáveis de Ambiente

- `VITE_API_URL` — base da API (padrão `http://localhost:8000`)

## Observações

- A loja **não** faz fallback para "8 primeiros produtos": sem curadoria, a seção simplesmente não
  aparece — é o comportamento esperado da curadoria (ver `docs/spec/home-highlights.md`).

## Avanço automático (2026-11-21)

O carrossel de destaques usa o mesmo relógio do outdoor da loja: avança um slide a cada cinco
segundos. O avanço é suspenso quando a aba do navegador está oculta ou quando uma transição já
está em andamento. Um timer de segurança de 550 ms libera o travamento caso o evento de
transição não chegue (movimento reduzido ou ambiente de teste).

| Cenário | Descrição |
|---------|-----------|
| C07 | Avança sozinho a cada cinco segundos |
| C08 | Não avança com a aba oculta |
| C09 | Não agenda intervalo quando não há rolagem |


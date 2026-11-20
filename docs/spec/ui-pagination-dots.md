# Padrão de Indicadores de Paginação em Bolhas

**Status:** Padrão obrigatório da Store  
**Domínio:** UI / Navegação  
**Componente de referência:** `store/src/components/ui/PaginationDots.tsx`

## 1. Objetivo

Substituir contadores textuais do tipo `1 / N` por **bolhas clicáveis** sempre que o usuário
precisar entender que existe mais de um item navegável em carrosséis, galerias de produto ou
visualizações ampliadas. A bolha ativa é mais larga e destacada; as demais ficam discretas.

## 2. Regra geral

- Todo indicador de posição **novo** deve usar este padrão.
- É **proibido** criar novos contadores `1 / N` em carrosséis ou galerias da Store.
- A paginação é usada apenas quando há **mais de um item**. Com um item só, nada é renderizado.
- O componente é "burro": recebe `total`, `activeIndex` e `onSelect`; toda lógica de navegação
  fica na página ou no carrossel que o consome.

## 3. Contrato do componente

| Prop | Tipo | Obrigatória | Descrição |
|------|------|-------------|-----------|
| `total` | `number` | sim | Quantidade de itens reais navegáveis |
| `activeIndex` | `number` | sim | Índice atual, começando em `0` |
| `onSelect` | `(index: number) => void` | sim | Navega até o índice escolhido |
| `tone` | `'brand' \| 'light'` | não | `brand` (padrão, fundo claro) ou `light` (fundo escuro) |
| `label` | `string` | não | Substantivo do rótulo acessível: `slide`, `foto` etc. |
| `testIdPrefix` | `string` | não | Prefixo dos `data-testid`, ex.: `carousel` → `carousel-dots` |
| `className` | `string` | não | Classes extras de posicionamento/responsividade |

## 4. Especificação visual

- Altura: `h-1.5`, formato `rounded-full`, espaçamento `gap-1.5`.
- Ativa: `w-5` e cor cheia — `bg-[var(--azul-profundo)]` no tema `brand`, `bg-white` no `light`.
- Inativas: `w-1.5` e opacidade reduzida — `/25` no tema `brand`, `/50` no `light`.
- Transição suave de largura/cor (`transition-all`).
- Foco visível com anel na cor `--dourado-suave` (ou branco no tema `light`).

## 5. Contagem

Cada bolha representa **um item real**, nunca clones de loop nem posições internas da trilha.

- Carrossel da Home: `total = quantidade de produtos`, `activeIndex = índice do primeiro produto real visível`.
- Galeria do produto: `total = quantidade de mídias da variante`, `activeIndex = índice da mídia atual`.

## 6. Acessibilidade

- Cada bolha é um `<button type="button">` com `aria-label` no formato `Ir para {label} {n}`.
- A bolha ativa possui `aria-current="true"`.
- Os `data-testid` seguem o padrão `{prefixo}-dots` e `{prefixo}-dot-{índice}`.

## 7. Aplicação atual

| Local | Responsividade | Prefixo de teste |
|-------|----------------|------------------|
| `store/src/components/Carousel.tsx` | `sm:hidden` — no desktop as setas continuam | `carousel` |
| `store/src/pages/ProductPage.tsx` (galeria) | `md:hidden` — no desktop as miniaturas continuam | `gallery` |

**Exceção temporária:** o lightbox da página de produto ainda exibe `1 / N` porque
`ProductPage.test.tsx` valida esse texto (`data-testid="lightbox-counter"`). A migração para
bolhas no lightbox depende de autorização para atualizar esse teste; quando ocorrer, deve usar
`tone="light"` e `testIdPrefix="lightbox"`.

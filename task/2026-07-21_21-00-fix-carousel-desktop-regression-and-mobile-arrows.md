# Correção de Regressão no Carousel Desktop e Setas no Mobile

**Data de Criação:** 2026-07-21 21:00
**Agente:** OpenCode (mimo-v2.5-free)

## Objetivo

Reverter as mudanças do commit `c9a1580c` que quebraram o layout do carousel no desktop e não corrigiram o problema real das setas no mobile. Aplicar a correção adequada para as setas sobrepondo os cards.

## Arquivos a Modificar

1. `store/src/components/Carousel.tsx` — Reverter padding/gap, corrigir setas
2. `store/src/components/BlogCarousel.tsx` — Mesmas correções
3. `store/src/components/ProductCard.tsx` — Restaurar max-w
4. `store/src/pages/blog/BlogPostPage.tsx` — Reverter largura dos cards

## Especificação Técnica

### 1. Carousel.tsx — Reverter e Corrigir

**Reverter container externo:**
```tsx
// DEPOIS (errado):
<div className="relative px-12 sm:px-14">

// VOLTAR AO ORIGINAL:
<div className="relative">
```

**Reverter cálculo do slideWidth:**
```tsx
// DEPOIS (errado):
const gapPx = 16;
const totalGap = gapPx * (itemsPerView - 1);
const slideWidth = viewportWidth > 0 ? (viewportWidth - totalGap) / itemsPerView : 0;

// VOLTAR AO ORIGINAL:
const slideWidth = viewportWidth > 0 ? viewportWidth / itemsPerView : 0;
```

**Reverter container flex (remover gap-4):**
```tsx
// DEPOIS (errado):
className={`flex gap-4 ${canLoop ? "" : "justify-center"}`}

// VOLTAR AO ORIGINAL:
className={`flex ${canLoop ? "" : "justify-center"}`}
```

**Restaurar px-4 nos slides:**
```tsx
// DEPOIS (errado):
className="shrink-0 py-2"

// VOLTAR AO ORIGINAL:
className="shrink-0 px-4 py-2"
```

**Corrigir setas — usar neg margin para posicionar FORA do conteúdo:**
```tsx
// ANTES (setas sobrepondo):
className="absolute left-0 sm:-left-2 top-1/2 ..."

// DEPOIS (setas fora):
className="absolute -left-5 sm:-left-2 top-1/2 ..."
// e
className="absolute -right-5 sm:-right-2 top-1/2 ..."
```

### 2. BlogCarousel.tsx — Mesmas Correções

Aplicar as mesmas alterações do Carousel.tsx.

### 3. ProductCard.tsx — Restaurar max-w

```tsx
// DEPOIS (errado):
className="... w-full cursor-pointer"

// VOLTAR AO ORIGINAL:
className="... max-w-[280px] mx-auto w-full cursor-pointer"
```

### 4. BlogPostPage.tsx — Reverter largura

```tsx
// DEPOIS (errado):
className="flex-shrink-0 w-[70vw] sm:w-[45vw] md:w-[280px] snap-start ..."

// VOLTAR AO ORIGINAL:
className="flex-shrink-0 w-[240px] md:w-[280px] snap-start ..."
```

## Critérios de Aceitação

- [ ] Carousel desktop mostra 4 cards preenchendo a tela (sem buraco à direita)
- [ ] Carousel mobile mostra 1 card por vez
- [ ] Setas ficam ao lado dos cards, não sobre eles (em todas as resoluções)
- [ ] BlogCarousel funciona igual ao Carousel principal
- [ ] ProductCard mantém largura máxima de 280px quando usado fora do carousel
- [ ] BlogPostPage mantém cards de 240px/280px
- [ ] Testes existentes continuam passando
- [ ] TypeScript typecheck passa

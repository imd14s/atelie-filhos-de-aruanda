# Correção de Cards do Carousel no Mobile — Cortados, Setas Sobrepondo e Tamanho Não Dinâmico

**Data de Criação:** 2026-07-21 19:30
**Agente:** OpenCode (mimo-v2.5-free)

## Objetivo

Corrigir 3 problemas inter-relacionados nos cards de produto do carousel da loja (Store) no modo mobile:
1. Cards cortados lateralmente
2. Setas de navegação se sobrepondo aos cards
3. Tamanho dos cards não dinâmico (fixo em 280px)

## Arquivos a Modificar

### Store Frontend
1. `store/src/components/Carousel.tsx` — Corrigir padding, gap e cálculo de slideWidth
2. `store/src/components/ProductCard.tsx` — Remover max-w fixo, tornar card dinâmico
3. `store/src/components/BlogCarousel.tsx` — Aplicar mesmas correções do Carousel
4. `store/src/pages/blog/BlogPostPage.tsx` — Ajustar carousel inline de produtos recomendados

## Especificação Técnica

### 1. Carousel.tsx — Correções de Layout

**Problema 1 (Cards cortados):** O `slideWidth` é calculado como `viewportWidth / itemsPerView`, mas cada slide tem `px-4` (32px total) que não é descontado do cálculo. No mobile, o card recebe menos 32px da viewport.

**Problema 2 (Setas sobrepondo):** As setas usam `absolute left-0` / `absolute right-0` dentro do mesmo container que os cards, sem padding externo.

**Correções:**

**a) Adicionar padding externo ao container (linha 113):**
```tsx
// ANTES:
<div className="relative">

// DEPOIS:
<div className="relative px-12 sm:px-14">
```

**b) Usar gap em vez de padding nos slides (linha 126):**
```tsx
// ANTES:
className="shrink-0 px-4 py-2"

// DEPOIS:
className="shrink-0 py-2"
```

E adicionar `gap-4` ao container flex (linha 116):
```tsx
// ANTES:
className={`flex ${canLoop ? "" : "justify-center"}`}

// DEPOIS:
className={`flex gap-4 ${canLoop ? "" : "justify-center"}`}
```

**c) Ajustar cálculo do slideWidth (linha 93):**
```tsx
// ANTES:
const slideWidth = viewportWidth > 0 ? viewportWidth / itemsPerView : 0;

// DEPOIS:
const gapPx = 16; // gap-4 = 16px
const totalGap = gapPx * (itemsPerView - 1);
const slideWidth = viewportWidth > 0 ? (viewportWidth - totalGap) / itemsPerView : 0;
```

### 2. ProductCard.tsx — Tamanho Dinâmico

**Problema:** O card tem `max-w-[280px]` fixo (linha 189), mas o `slideWidth` varia com a viewport.

**Correção (linha 189):**
```tsx
// ANTES:
className="product-card group relative flex flex-col h-full bg-white overflow-hidden shadow-sm hover:shadow-md transition-all duration-300 rounded-sm border border-gray-100 max-w-[280px] mx-auto w-full cursor-pointer"

// DEPOIS:
className="product-card group relative flex flex-col h-full bg-white overflow-hidden shadow-sm hover:shadow-md transition-all duration-300 rounded-sm border border-gray-100 w-full cursor-pointer"
```

Remover `max-w-[280px] mx-auto` — o card agora ocupa 100% da largura do slide, que já é calculada dinamicamente.

### 3. BlogCarousel.tsx — Mesmas Correções

Aplicar as mesmas alterações do Carousel.tsx:
- Padding externo: `px-12 sm:px-14` no container (linha 122)
- Gap: adicionar `gap-4` no container flex (linha 125)
- Remover `px-4` dos slides (linha 135)
- Ajustar cálculo do `slideWidth` (linha 102)

### 4. BlogPostPage.tsx — Carousel Inline

**Correção (linha 269):**
```tsx
// ANTES:
className="flex-shrink-0 w-[240px] md:w-[280px] snap-start transition-transform duration-300 hover:scale-[1.02]"

// DEPOIS:
className="flex-shrink-0 w-[70vw] sm:w-[45vw] md:w-[280px] snap-start transition-transform duration-300 hover:scale-[1.02]"
```

Usar unidades responsivas (`vw`) para o mobile, mantendo 280px no desktop.

## Critérios de Aceitação

- [ ] Cards não são cortados lateralmente em nenhuma resolução (mobile, tablet, desktop)
- [ ] Setas de navegação ficam ao lado dos cards, não sobre eles
- [ ] Cards se adaptam dinamicamente à largura disponível no slide
- [ ] Carousel funciona corretamente em todos os breakpoints (mobile < 640px, tablet >= 640px, desktop >= 1024px)
- [ ] Loop infinito do carousel continua funcionando sem flashes
- [ ] BlogCarousel aplica as mesmas correções
- [ ] Carousel de produtos recomendados no blog funciona em mobile
- [ ] Todos os testes existentes passam
- [ ] TypeScript typecheck passa com `npx tsc --noEmit`

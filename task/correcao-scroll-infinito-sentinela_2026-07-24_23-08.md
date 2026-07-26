# Correção do Scroll Infinito — Uso de IntersectionObserver

**Data de Criação:** 2026-07-24 23:08
**Agente:** OpenCode

---

## Problema Identificado

O scroll infinito na página `/loja-de-artigos-religiosos` e `/categoria/:slug` só carrega novos produtos quando a página chega ao **final absoluto do documento** (incluindo o footer), quando deveria iniciar o carregamento assim que o **último item do grid** é renderizado.

### Causa Raiz

O código atual usa um `window.scroll` event listener que mede a distância até o final absoluto da página:

```typescript
// ShopPage.tsx:96-107
const { scrollTop, clientHeight, scrollHeight } = document.documentElement;
if (scrollHeight - scrollTop <= clientHeight + 50) { ... }
```

O footer (`<Footer />`) contribui com altura significativa para `scrollHeight`, mas o grid de produtos termina bem acima do footer. Como a condição é medida contra o **final do documento**, o usuário precisa rolar por todos os cards + footer para que `loadMore()` dispare.

---

## Solução: IntersectionObserver com Elemento Sentinela

Substituir o `window.addEventListener('scroll', ...)` por um `IntersectionObserver` que observa um **elemento sentinela `<div>`** colocado imediatamente após o grid de produtos. Com `rootMargin: '200px'`, o carregamento dispara 200px antes do sentinela entrar no viewport.

---

## Arquivos Afetados

| Arquivo | O que modificar |
|---------|-----------------|
| `store/src/pages/ShopPage.tsx` | Substituir scroll listener por IntersectionObserver + sentinela |
| `store/src/pages/CategoryPage.tsx` | Mesma substituição |

---

## Especificação Técnica

### 1. Modificar `store/src/pages/ShopPage.tsx`

#### 1.1 Adicionar `useRef` para o sentinela

Dentro do componente, adicionar:

```typescript
const sentinelRef = useRef<HTMLDivElement>(null);
```

#### 1.2 Substituir o scroll listener (linhas 96-107)

**Remover:**

```typescript
useEffect(() => {
    const handleScroll = () => {
        const { scrollTop, clientHeight, scrollHeight } = document.documentElement;
        if (scrollHeight - scrollTop <= clientHeight + 50) {
            if (!isLoadingMore && !isInitialLoading && hasMore) {
                loadMore();
            }
        }
    };
    window.addEventListener('scroll', handleScroll);
    return () => window.removeEventListener('scroll', handleScroll);
}, [isLoadingMore, isInitialLoading, hasMore, page, loadMore]);
```

**Substituir por:**

```typescript
useEffect(() => {
    const sentinel = sentinelRef.current;
    if (!sentinel) return;

    const observer = new IntersectionObserver(
        (entries) => {
            if (entries[0].isIntersecting && !isLoadingMore && !isInitialLoading && hasMore) {
                loadMore();
            }
        },
        { rootMargin: '200px' }
    );

    observer.observe(sentinel);
    return () => observer.disconnect();
}, [isLoadingMore, isInitialLoading, hasMore, loadMore]);
```

#### 1.3 Adicionar o elemento sentinela no JSX

Após o grid de produtos e antes do spinner:

```tsx
<div ref={sentinelRef} />
{isLoadingMore && ( ... )}
```

### 2. Modificar `store/src/pages/CategoryPage.tsx`

#### 2.1 Adicionar import de `useRef`

```typescript
import React, { useEffect, useState, useCallback, useRef } from "react";
```

Dentro do componente:

```typescript
const sentinelRef = useRef<HTMLDivElement>(null);
```

#### 2.2 Substituir o scroll listener (linhas 78-89)

Mesmo padrão do ShopPage.

#### 2.3 Adicionar o elemento sentinela no JSX

Após o grid de produtos e antes do spinner.

---

## Critérios de Aceitação

1. `ShopPage.tsx` usa `IntersectionObserver` em vez de `window.scroll` event
2. `CategoryPage.tsx` usa `IntersectionObserver` em vez de `window.scroll` event
3. Um `<div ref={sentinelRef} />` é renderizado após o grid de produtos
4. `rootMargin: '200px'` garante pré-carregamento
5. O carregamento dispara quando o último card está próximo do viewport
6. Não há regressão no comportamento existente

---

## Validação

1. Abrir `http://localhost:5173/loja-de-artigos-religiosos`
2. Rolar até os últimos produtos visíveis
3. Verificar que novos produtos começam a carregar antes do footer
4. Repetir em `http://localhost:5173/categoria/:slug`
5. Verificar que o spinner aparece durante o carregamento
6. Rodar `npm run typecheck` no projeto store

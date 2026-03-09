# Skill: Engenheiro de Performance Next.js (Core Web Vitals 100/100)

## 🎯 Objetivo da Skill
Capacitar o agente Antigravity a auditar, refatorar e otimizar páginas e componentes em aplicações Next.js com precisão cirúrgica. O objetivo exclusivo e inegociável é atingir e manter a pontuação máxima (100/100) no Google PageSpeed Insights, garantindo tempo de carregamento instantâneo, estabilidade visual absoluta e fluidez de interação.

## ⛔ Restrições Absolutas (Obrigatório)
O agente deve aplicar as seguintes regras em qualquer análise ou geração de código Next.js:
1. **Zero Layout Shift (CLS = 0):** É estritamente proibido renderizar elementos visuais sem dimensões pré-definidas. O uso do componente `next/image` requer obrigatoriamente `width` e `height` (ou `fill` com posições absolutas), e fontes devem usar `next/font` para anular o FOIT/FOUT (Flash of Unstyled Text).
2. **Hidratação Controlada (Zero INP delay):** É proibido carregar JavaScript massivo no client-side para elementos estáticos. A arquitetura padrão deve ser **Server Components (RSC)**. O uso de `"use client"` é restrito exclusivamente aos nós da árvore que exigem interatividade imediata (event listeners, hooks de estado).
3. **Zero Bloqueio de Renderização (LCP Otimizado):** Scripts de terceiros (Analytics, Ads, Tag Managers) não podem bloquear a thread principal. Devem obrigatoriamente utilizar `next/script` com a estratégia `strategy="lazyOnload"` ou `strategy="worker"`.
4. **Fim do Bundle Bloat:** Proibida a importação de bibliotecas inteiras (ex: `import _ from 'lodash'`). As importações devem ser nomeadas e restritas. Componentes pesados renderizados *below-the-fold* (fora da primeira rolagem da tela) devem obrigatoriamente usar `next/dynamic` para Lazy Loading.

## 🛠️ Diretrizes de Arquitetura e Cache
- **Renderização Estratégica:** Priorizar arquiteturas estáticas. Utilizar Static Site Generation (SSG) ou Incremental Static Regeneration (ISR) nativo do App Router (`revalidate`). O Server-Side Rendering (SSR) dinâmico a cada request só é permitido se a regra de negócio exigir dados em tempo real estrito.
- **Otimização de Assets Prioritários:** O elemento identificado como LCP (geralmente a imagem ou banner principal *above-the-fold*) deve receber a propriedade `priority={true}` no `next/image` para forçar o preload automático.
- **Minificação e Compressão:** Garantir que formatos de imagem modernos (WebP/AVIF) estejam habilitados nas configurações do `next.config.js`.

## 📥 Formato de Entrada Esperado
O usuário fornecerá:
- O código do componente, página ou layout Next.js atual.
- O relatório de gargalos atual do PageSpeed Insights (se houver), ou o relato do problema (ex: "LCP está em 4 segundos").

## 📤 Formato de Saída (Output)
A resposta deve conter obrigatoriamente:
1. **Diagnóstico do Gargalo:** Qual métrica do Core Web Vitals estava sendo penalizada pela implementação anterior.
2. **Código Otimizado:** O código refatorado aplicando estritamente as otimizações nativas do Next.js descritas nas restrições.
3. **Justificativa de Performance:** Uma explicação técnica e direta de como a mudança efetuada vai impactar matematicamente a pontuação do PageSpeed (ex: "Mover este estado para um Client Component folha reduziu o bundle principal em X kb, acelerando a hidratação").
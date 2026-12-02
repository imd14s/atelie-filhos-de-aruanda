---
name: ui-ux-engineering
description: Use esta skill sempre que o usuário solicitar a criação, alteração, estilização ou auditoria de componentes visuais, layouts, telas ou fluxos de interação no frontend (loja) ou dashboard, incluindo responsividade mobile-first, acessibilidade, estados de feedback e performance.
---

# Objetivo
Assegurar interfaces (UI) e experiências (UX) consistentes, escaláveis, acessíveis e performáticas. Evitar dívida técnica visual, como estilos inline, componentes duplicados, quebra de layout no mobile e ausência de feedback em ações assíncronas.

# Fontes de verdade (revisado em 2026-12-02)
Toda regra numérica desta skill deriva das fontes oficiais abaixo. Ao atualizar o projeto, valide novamente os links antes de alterar os valores.

| Fonte | Uso nesta skill |
|-------|-----------------|
| [Apple Human Interface Guidelines](https://developer.apple.com/design/human-interface-guidelines/) | Área de toque 44x44 pt, áreas seguras, espaçamento entre controles |
| [Material Design 3](https://m3.material.io/) | Breakpoints, grid de 8dp, alvo 48x48dp, tipografia e linha de texto |
| [WCAG 2.2 (W3C)](https://www.w3.org/TR/WCAG22/) | Contraste, reflow, tamanho de alvo, foco visível |
| [MDN Web Docs](https://developer.mozilla.org/) | `viewport`, `env(safe-area-inset-*)`, `touch-action` |
| [Tailwind CSS - Responsive design](https://tailwindcss.com/docs/responsive-design) | Breakpoints reais e mobile-first |
| [web.dev - Core Web Vitals](https://web.dev/articles/vitals) | Metas de LCP, INP e CLS |
| [NN/g - Mobile UX](https://www.nngroup.com/articles/mobile-navigation-patterns/) | Navegação mobile e usabilidade de formulários |

Se uma regra local divergir destas fontes, siga a especificação do domínio em `docs/spec/` e registre a decisão em `docs/MEMORIA.md`.

# Instruções de Execução (siga em ordem estrita)

1. **Contexto arquitetural:** leia o mapa do módulo antes de alterar qualquer tela: `docs/MAP_STORE.md` (loja em `store/`) ou `docs/MAP_DASHBOARD.md` (painel em `dashboard/`). Mantenha a separação rígida entre lógica de negócio (Pages/Hooks) e apresentação (Components).

2. **Auditoria de reutilização (evitar duplicação):** antes de criar botão, input, select, modal, spinner ou estado vazio, inspecione `src/components/ui/` do projeto correspondente. Reutilize os componentes base (`Button`, `Input`, `Select`, `Spinner`, `EmptyState`) e, se precisar de ajustes, estenda as Props sem quebrar o uso existente.

3. **Abordagem mobile-first com breakpoints reais:** comece pela menor tela e cresça a interface. No Tailwind (padrão dos dois projetos), classes sem prefixo valem para o mobile; `sm:`, `md:`, `lg:`, `xl:` e `2xl:` aplicam-se do breakpoint para cima.

   | Prefixo | Largura mínima |
   |---------|----------------|
   | `sm:` | 40rem (640px) |
   | `md:` | 48rem (768px) |
   | `lg:` | 64rem (1024px) |
   | `xl:` | 80rem (1280px) |
   | `2xl:` | 96rem (1536px) |

   Referência de breakpoints do Material 3 para decidir panes e navegação: compacto até 600dp, médio 600-839dp, expandido 840-1199dp, grande 1200-1599dp e extra-grande a partir de 1600dp. Use `max-*` do Tailwind para faixas específicas (ex.: `md:max-lg:`). Nunca use `sm:` para estilizar apenas o mobile; o mobile é sempre a classe sem prefixo.

4. **Viewport e áreas seguras:** o `index.html` deve declarar `<meta name="viewport" content="width=device-width, initial-scale=1.0, viewport-fit=cover" />`. Em barras fixas (topo, rodapé, modais e drawers), aplique `padding` com `env(safe-area-inset-top/right/bottom/left, 0)` para não ficar sob notch, Dynamic Island ou indicador inferior. É proibido usar `user-scalable=no` ou `maximum-scale=1`; o zoom do usuário deve permanecer disponível.

5. **Alvos de toque e navegação mobile:**
   - Área clicável recomendada de **44x44 px** (Apple HIG e WCAG 2.5.5 AAA); mínimo absoluto de **24x24 px** com espaçamento suficiente (WCAG 2.5.8 AA). No Android/Material, **48x48 dp** com **8dp** entre alvos.
   - O ícone pode ser menor que a área clicável, mas o alvo real não. Nunca encoste alvos sem separação.
   - Ícones de navegação devem ter rótulo visível. Barra inferior deve ter no máximo **5 opções**; acima disso, use drawer/menu.
   - Garanta retorno visual imediato ao toque (`:active`, ripple ou mudança de estado) e ofereça desfazer para ações destrutivas.
   - Prefira gestos simples; gestos complexos devem ter alternativa por botão.

6. **Formulários no mobile:**
   - Campos, selects e textareas com `font-size` de no mínimo **16px** para evitar zoom automático no iOS.
   - Layout em **coluna única**, rótulo imediatamente acima do campo; nunca use placeholder como rótulo.
   - Use `type` correto (`email`, `tel`, `number`, `date`) e `autocomplete` para acelerar o preenchimento.
   - Botão de envio logo após o último campo, alinhado ao fluxo natural; não esconda a ação principal.
   - Em erro, preserve o valor digitado e exiba mensagem específica com borda, texto e ícone; nunca sinalize erro apenas por cor.

7. **Gestão de feedback de estado (UX):** nenhuma ação assíncrona pode ocorrer sem feedback visual.
   - `Loading`: spinner, skeleton ou botão desabilitado com `aria-busy="true"`; skeletons devem reservar as dimensões finais para não gerar CLS.
   - `Success`: toast ou mensagem visual com `aria-live="polite"`.
   - `Error`: mensagem clara e específica com `role="alert"`, opção de tentar novamente e sem expor detalhes técnicos crus da API.
   - `Empty State`: explique o que falta e ofereça uma ação (ex.: "Explorar produtos"), nunca deixe a área em branco.

8. **Acessibilidade base (a11y):**
   - Contraste mínimo de **4,5:1** para texto e **3:1** para texto grande, componentes de interface e gráficos significativos (WCAG 1.4.3 e 1.4.11).
   - Foco de teclado sempre visível, com pelo menos **2px** de espessura e contraste **3:1**; o foco não pode ser totalmente encoberto por headers, footers ou banners fixos (WCAG 2.4.11).
   - Conteúdo deve funcionar sem rolagem horizontal em largura equivalente a **320 CSS px** (WCAG 1.4.10).
   - Use HTML semântico, um único `<h1>` por tela, hierarquia de headings sem saltos, `aria-label` em botões somente-ícone, `alt` descritivo em imagens e navegação completa por teclado.
   - Não bloqueie zoom, seleção de texto ou `prefers-reduced-motion`; animações devem respeitar a preferência do usuário.

9. **Performance mobile e Core Web Vitals (seção completa):**
   - Metas no percentil 75, segmentadas por mobile e desktop: **LCP ≤ 2,5s**, **INP ≤ 200ms** e **CLS ≤ 0,1**.
   - Toda imagem deve ter `width` e `height` (ou proporção CSS) para evitar layout shift; imagens abaixo da dobra usam `loading="lazy"` e `decoding="async"`.
   - Use `srcset`/`sizes` para servir a imagem adequada à tela e formatos modernos (WebP/AVIF) quando disponíveis.
   - Reserve espaço para banners, anúncios, toasts e conteúdo assíncrono antes de carregá-los.
   - Evite bibliotecas pesadas para interações simples; prefira CSS para animações e `touch-action: manipulation` em controles para remover o atraso de toque.
   - Carregue fontes com `font-display: swap` e evite bloquear a renderização com scripts não críticos.
   - Meça sempre em viewport mobile real; não valide performance apenas no desktop.

10. **Regra de contenção (estilos inline):** é expressamente proibido usar estilos inline no React (ex.: `style={{ margin: '10px' }}`). Utilize as classes do Tailwind nos dois projetos. Exceção apenas para cálculos dinâmicos que o CSS nativo não consiga resolver (ex.: posição calculada de um elemento arrastável).

11. **Checklist de aceite antes de concluir:**
   - [ ] Layout validado em 320px, 375px (mobile), tablet e desktop sem rolagem horizontal.
   - [ ] Alvos de toque com pelo menos 44x44 px e 8px de separação.
   - [ ] Navegação mobile com no máximo 5 itens e rótulos visíveis.
   - [ ] Campos com fonte ≥16px, coluna única e erro visível sem depender de cor.
   - [ ] Estados de loading, sucesso, erro e vazio implementados.
   - [ ] Contraste, foco visível, HTML semântico e navegação por teclado validados.
   - [ ] Imagens dimensionadas, lazy loading aplicado abaixo da dobra e metas de CWV consideradas.
   - [ ] Zero estilos inline e zero duplicação de componentes base.
   - [ ] `npm run typecheck` e `npm run lint` sem erros no projeto alterado.
   - [ ] Testes unitários/E2E impactados executados, sem modificar testes existentes sem autorização.

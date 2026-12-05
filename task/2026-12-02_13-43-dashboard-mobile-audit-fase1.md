# Dashboard Mobile - Auditoria e Correção (Fase 1)

**Data de Criação:** 2026-12-02 13:43
**Agente:** opencode/big-pickle

## Objetivo
Corrigir os principais problemas de usabilidade mobile no Dashboard Admin, priorizando shell/layout, fluxos quebrados e acessibilidade base, sem alterar regras de negócio ou testes existentes.

## Escopo da Fase 1
- Ajustes globais seguros de viewport e rolagem.
- Shell/layout mobile: safe-area, alvos de toque, drawer com Escape e comportamento acessível.
- Modal base responsivo e modal de Equipe compatível com telas pequenas.
- Fluxos quebrados: Mensagens e Moderação de Comentários do Blog navegáveis no mobile.
- Tabelas críticas com estratégia híbrida (cards/scroll horizontal) nas áreas de maior uso.

## Arquivos-alvo
- `dashboard/index.html`
- `dashboard/src/index.css`
- `dashboard/src/components/layout/DashboardLayout.tsx`
- `dashboard/src/components/ui/BaseModal.tsx`
- `dashboard/src/pages/settings/TeamPage.tsx`
- `dashboard/src/pages/crm/MessagesPage.tsx`
- `dashboard/src/pages/blog/BlogCommentsPage.tsx`
- Páginas com tabelas críticas (conforme auditoria): `OrdersList`, `ProductsPage`, `ClientsPage`, `TeamPage`, `SubscribersPage`, `CouponList`, `AffiliateList/Detail`, e tabelas sem `overflow-x-auto`.

## Especificação Técnica
1. **Viewport/safe-area**: incluir `viewport-fit=cover`; usar `env(safe-area-inset-*)` em header/drawer/modais fixos quando aplicável.
2. **Scroll global**: remover restrição global que impede rolagem natural no mobile; manter scroll no container principal.
3. **Alvos de toque**: botões interativos críticos com área mínima ~44x44px e espaçamento adequado.
4. **Drawer mobile**: fechar por Escape, evitar sobreposição/confusão de foco básica, manter `aria-label`.
5. **Mensagens**: lista e detalhe não podem ficar lado a lado espremidos no mobile; usar fluxo lista -> detalhe com botão voltar.
6. **Comentários do Blog**: detalhe/resposta acessível no mobile (sem `hidden md:flex` bloqueante).
7. **Tabelas**: evitar overflow horizontal da página; usar `overflow-x-auto`/`min-w-*` em densas e cards em listas de alto uso quando viável.

## Critérios de Aceitação
- Nenhuma rolagem horizontal da página em 320px nas telas ajustadas.
- Menu mobile utilizável com toque e fechamento por Escape.
- Mensagens e Moderação de Comentários utilizáveis em mobile.
- Modal de Equipe não estoura a viewport.
- `npm run typecheck` e `npm run lint` no dashboard passam; testes impactados executados sem alterar testes.

## Validação
- `cd dashboard; npm run typecheck`
- `cd dashboard; npm run lint`
- `cd dashboard; npx jest --runInBand <testes impactados>`

## Status
- Fase 1 implementada em `dev` com commits atômicos.
- `typecheck` e `lint` limpos.
- Testes impactados (Produtos, Destaques da Home, Cupons, Dashboard, Pedidos) executados: 5 suítes / 39 testes verdes.
- Pendente Fase 2: demais telas, revisão ampla de inputs/tipografia e validação visual em 320px/375px.

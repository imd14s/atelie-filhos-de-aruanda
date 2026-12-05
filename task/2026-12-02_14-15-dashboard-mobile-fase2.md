# Dashboard Mobile - Correção Fase 2

**Data de Criação:** 2026-12-02 14:15
**Agente:** opencode/big-pickle

## Objetivo
Completar a adaptação mobile do Dashboard Admin após a Fase 1, cobrindo páginas restantes, tipografia mínima, cabeçalhos responsivos e pontos de overflow identificados na auditoria.

## Escopo
- Cabeçalhos de página: empilhar no mobile (`flex-col sm:flex-row`) onde houver `flex justify-between items-center`.
- Larguras fixas frágeis (`w-96`, `w-80`, `w-[...]`) em modais/painéis, com `max-w-* w-full`.
- Alturas `100vh` remanescentes para `100dvh`.
- Grids sem breakpoint mobile e filtros com largura fixa.
- Tipografia abaixo de 12px (`text-[9px]`, `text-[10px]`, `text-[11px]`) elevada para legibilidade mínima.
- Tabelas/listas densas: garantir scroll horizontal ou layout mobile adequado.
- Ajustes pontuais em páginas de maior uso: Dashboard, Pedidos, Produtos, Afiliados, Marketing, Blog, Configurações.

## Critérios de Aceitação
- Sem overflow horizontal em 320px nas páginas ajustadas.
- Ações principais acessíveis por toque (mín. 44px nos controles críticos).
- `npm run typecheck` e `npm run lint` passam.
- Testes impactados passam; sem alteração de testes existentes.

## Validação
- `cd dashboard; npm.cmd run typecheck`
- `cd dashboard; npm.cmd run lint`
- `cd dashboard; npx.cmd jest --runInBand <impactados>`
- `bash scripts/dashboard.sh`

## Status
- Concluída em `dev` com commits atômicos.
- Cabeçalhos das páginas restantes empilhados no mobile; ações principais em largura total.
- Grids densos de formulários, modais e dashboard agora colapsam para uma coluna no mobile.
- Campos com fonte mínima de 16px e botões com altura mínima de 44px no mobile.
- Filtros de Pedidos, Produtos e Auditoria ocupam largura total no mobile.
- Tabelas remanescentes com scroll horizontal controlado (`min-w-*`).
- Validação completa: typecheck, lint, 46 suítes / 422 testes verdes (1 ignorado) e build de produção OK.

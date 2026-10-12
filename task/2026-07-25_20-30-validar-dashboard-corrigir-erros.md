# Validar Dashboard via scripts/dashboard.sh e corrigir erros

**Data de Criação:** 2026-07-25 20:30
**Agente:** opencode

## Objetivo
Executar `scripts/dashboard.sh` (typecheck + lint + testes + build), identificar e corrigir todos os erros até a suíte passar 100%.

## Arquivos a Modificar
- A definir após saída do script.
- NÃO modificar: `dashboard.sh`, `pre-push.sh`, configs de lint

## Especificação Técnica
1. Rodar `bash scripts/dashboard.sh` → capturar erros
2. Classificar (typecheck, lint, teste, build)
3. Corrigir cada erro respeitando:
   - TypeScript estrito (zero `any`/`@ts-ignore`)
   - Padrões do Dashboard (CLAUDE.md/AGENTS.md)
4. Rodar novamente até `✅ TUDO LIMPO!`
5. Documentar lições pertinentes em `docs/MEMORIA.md`

## Restrições
- NÃO usar `any` ou `@ts-ignore`
- NÃO modificar testes sem autorização (apenas se houver divergência legítima com a spec)
- Single-agent na branch `dev`
- Commits atômicos e pequenos

## Critérios de Aceitação
- `bash scripts/dashboard.sh` retorna exit 0
- Log mostra typecheck/lint/testes/build verdes
- Sem regressão

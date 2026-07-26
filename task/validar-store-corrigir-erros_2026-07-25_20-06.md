# Validar Store via scripts/store.sh e corrigir erros

**Data de Criação:** 2026-07-25 20:06
**Agente:** opencode

## Objetivo
Executar o script `scripts/store.sh` que valida a Store (typecheck + lint + testes + build), identificar todos os erros retornados e corrigi-los até a suíte passar 100%.

## Arquivos a Modificar
- A definir após a saída do script. Provavelmente:
  - `store/src/**/*.tsx` ou `*.ts` (erros de typecheck)
  - `store/src/**/*.test.tsx` (erros de teste)
  - `store/.env` / `store/vite.config.ts` (caso necessário)
- NÃO modificar: `store.sh`, `pre-push.sh`, configs de lint

## Especificação Técnica
1. Executar `bash scripts/store.sh` e capturar log completo
2. Classificar erros por categoria: typecheck, lint, teste, build
3. Para cada erro:
   - Localizar arquivo:linha
   - Aplicar correção mínima (preservando regras de TypeScript estrito e Clean Code do Store)
4. Rodar novamente até `✅ TUDO LIMPO!`
5. Documentar lições relevantes em `docs/MEMORIA.md`

## Restrições
- NÃO usar `any` ou `@ts-ignore`
- NÃO modificar testes sem autorização (mas como store é projeto frontend — valido a regra do backend; no store, pode-se atualizar testes para alinhá-los se houver divergência legítima com a spec)
- Manter `dev` como branch de trabalho (single-agent)
- Commits atômicos e pequenos (um por categoria de erro corrigido)

## Critérios de Aceitação
- Script `scripts/store.sh` retorna `exit 0`
- Log mostra: typecheck verde, lint verde, testes verdes, build verde
- Sem regressão introduzida

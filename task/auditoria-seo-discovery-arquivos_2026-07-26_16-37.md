# Auditoria SEO - Discovery Files (Sitemap, robots.txt, llms.txt, manifest.json)

**Data de Criação:** 2026-07-26 16:37
**Agente:** OpenCode (Claude)

## Objetivo da Task

Padronizar os 4 arquivos de descoberta do site (`sitemap.xml`, `robots.txt`, `llms.txt`, `manifest.json`) como fontes únicas de verdade, removendo arquivos estáticos obsoletos e substituindo por SSR (serverless functions) na Vercel. Inclui correção de conformidade com specs oficiais e adequação ao nicho afro-brasileiro.

## Problemas Identificados (da auditoria)

| Arquivo | Problema | Severidade |
|---------|----------|------------|
| `store/public/sitemap.xml` | Conflito entre estático e SSR; dados desatualizados | Alta |
| `store/public/llms.txt` | Não conforme spec oficial (usa `###` em vez de `##`, formato de link errado, sem `## Optional`); Lighthouse penaliza | Alta |
| `store/public/robots.txt` | Estático; não cobre `/carrinho`, `/checkout`, `/cancelar-inscricao`; não permite bots de IA | Média |
| `store/public/manifest.json` | Faltam PNGs dedicados por tamanho; falta campo `id`; falta `<link rel="manifest">` no `index.html` | Alta |
| `store/index.html` | Sem referência ao manifest.json | Alta |

## Arquivos a Modificar

| Arquivo | Ação | Finalidade |
|---------|------|------------|
| `store/public/sitemap.xml` | Remover | Substituído por SSR |
| `store/public/llms.txt` | Remover | Substituído por SSR |
| `store/public/robots.txt` | Remover | Substituído por SSR |
| `store/scripts/generate-llms.ts` | **Criar** | Geração do llms.txt (híbrida: SSR + build) |
| `store/api/llms.txt.ts` | **Criar** | Serverless function para /llms.txt |
| `store/api/robots.txt.ts` | **Criar** | Serverless function para /robots.txt |
| `store/vercel.json` | Modificar | Rewrites para /llms.txt e /robots.txt |
| `store/package.json` | Modificar | prebuild gera public/llms.txt |
| `store/.gitignore` | Modificar | Ignorar public/llms.txt e public/sitemap.xml |
| `store/public/logo-144.png` | **Criar** | Ícone 144x144 (via sharp) |
| `store/public/logo-152.png` | **Criar** | Ícone 152x152 |
| `store/public/logo-192.png` | **Criar** | Ícone 192x192 |
| `store/public/logo-512.png` | **Criar** | Ícone 512x512 |
| `store/public/manifest.json` | Modificar | Adicionar `id`, ajustar `icons[].src` e `purpose` |
| `store/index.html` | Modificar | Adicionar `<link rel="manifest">` |
| `docs/spec/seo.md` | Modificar | Documentar nova arquitetura SSR dos 4 discovery files |
| `docs/MEMORIA.md` | Modificar | Registrar decisão + limitações conhecidas |
| `docs/MASTER_INDEX.md` | Modificar | Adicionar discovery files no bloco SEO |

## Ordem dos Commits (atômica)

1. `chore(seo): remove stale static sitemap.xml (kept SSR route only)`
2. `chore(seo): remove malformed static robots.txt and llms.txt (replaced by SSR)`
3. `feat(seo): add llms.txt SSR endpoint with spec-compliant generator`
4. `feat(seo): add robots.txt SSR endpoint to kill static divergence`
5. `chore(deploy): wire /llms.txt and /robots.txt SSR routes in vercel.json`
6. `chore(deps): install sharp for icon generation; add prebuild script for llms.txt`
7. `chore(git): ignore generated public/llms.txt and public/sitemap.xml`
8. `feat(pwa): generate dedicated 144/152/192/512 icon PNG variants`
9. `fix(pwa): bring manifest.json into compliance (id, icons.src, purpose)`
10. `fix(seo): declare <link rel="manifest"> in index.html`
11. `docs(seo): align docs/spec/seo.md with new SSR discovery architecture`
12. `docs: log SEO discovery audit decision and known limitations in MEMORIA.md`
13. `docs: update MASTER_INDEX.md SEO section with manifest and llms entries`

## Validação

- `npm run typecheck` — zero erros
- `npm run lint` — zero warnings/erros
- `npm run build` — gera `public/sitemap.xml` e `public/llms.txt` (em ambiente sem VERCEL)
- `curl http://localhost:5173/llms.txt` — Markdown: H1 + blockquote + listas H2 + seção Optional
- `curl http://localhost:5173/robots.txt` — texto puro com Allow/Disallow/Sitemap e User-agent llms
- `curl http://localhost:5173/sitemap.xml` — XML válido (<?xml, <urlset>, <loc>)
- `curl http://localhost:5173/manifest.json` — JSON com id, icons com src distintos

## Observações

- **Não modificar testes E2E existentes** (estender `seo-complete.spec.ts` será task dedicada)
- **Não mexer no backend** (regra 3)
- **Não mexer em configs de lint/pre-push** (regra 4)
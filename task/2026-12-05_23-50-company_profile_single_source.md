# Cadastro único "Dados da Empresa"

**Data de Criação:** 2026-12-05 23:50
**Agente:** Claude Code (Opus 5.5)
**Branch/Worktree:** `company-profile` em `../atelie-company-profile`

## Objetivo
Eliminar a duplicação dos dados da empresa (razão social, CNPJ, IE, endereço, contato, site, logo,
redes sociais). Um único cadastro em **Configurações › Empresa**, usado por frete, NF-e, e-mails, loja e
SEO. Cada módulo mantém apenas o que é exclusivo dele. Nada de domínio/e-mail fixo no código: o admin
cadastra e o sistema usa (decisão do usuário).

## Diagnóstico (auditoria 2026-12-05)
- CNPJ, IE, endereço/CEP e telefone digitados em "Remetente & Envio" (`system_config.MELHOR_ENVIO_SELLER`)
  e em "Nota Fiscal" (`fiscal_settings`), sem sincronia.
- Nome, e-mail, site, logo e WhatsApp repetidos em `email_signatures` e `email_configs`.
- ~40 valores fixos no código (loja: rodapé, contato, políticas, JSON-LD ×3, SEO, sitemap/llms/robots;
  backend: templates de e-mail, `BrandPalette`, default do frete, prompts de IA, feed, validador).
- Dois domínios e dois e-mails diferentes fixos no código.

## Especificação técnica
Ver plano aprovado (`~/.claude/plans/investigue-o-sistema-de-refactored-spring-of-42a5b1b5-...md`):
1. **Etapa 1:** tabela `company_profile` (V22, migração de dados de `fiscal_settings` e
   `MELHOR_ENVIO_SELLER`), domínio `domain/company`, `CompanyProfileService`, `GET/PUT /api/admin/company`,
   `GET /api/public/company` (só campos públicos), frete e NF-e lendo da empresa, página Empresa no painel,
   "Remetente & Envio" → "Envio", Nota Fiscal só confere o emitente. V23 remove colunas de empresa de
   `fiscal_settings`.
2. **Etapa 2:** e-mails (templates, assinatura, rodapé, redes) usando a empresa.
3. **Etapa 3:** loja lendo `/api/public/company` (rodapé, contato, políticas, JSON-LD único, SEO).
4. **Etapa 4:** limpeza (yml morto, `SignaturesPage`, prompts de IA, User-Agent, validador de domínio).

## Regras de compatibilidade
- Contrato de `/api/admin/orders/melhor-envio/seller-config` mantido.
- Testes existentes com textos fixos não são alterados: empresa vazia = comportamento atual (fallback).
- Testes alterados com autorização (plano aprovado): `FiscalSettingsServiceDDTTest`, `FiscalFixtures`,
  `InvoiceSettingsPage.test.tsx` (emitente sai da configuração fiscal).

## Critérios de aceitação
- [x] Dados da empresa digitados uma única vez; frete e NF-e usam o mesmo cadastro.
- [x] Dados existentes migrados automaticamente (V22; V23 remove as colunas antigas da NF-e).
- [x] Endpoint público não expõe IE, CPF nem endereço completo.
- [x] E-mails e loja exibem os dados cadastrados (fallback atual quando vazio).
- [x] Backend compila; testes novos e impactados verdes (737); typecheck/lint zerados; Jest do painel (25) e da loja (166) verdes.
- [x] Specs, MASTER_INDEX e MEMORIA atualizados (`docs/spec/company-profile.md`).

## Etapa 4 (2026-12-07)
- [x] Prompts de IA (produto, blog, capa, descrição) e prompts padrão do painel usam o nome da empresa.
- [x] Feed do Google Shopping: nome, marca e site da empresa; yml só como reserva.
- [x] Validador de mídia: site da empresa (com subdomínios) + host do armazenamento; domínio fixo removido.
- [x] yml: removidas chaves mortas `app.melhorenvio.seller-name/seller-email` e `app.urls.frontend`.
- [x] Página antiga de Assinaturas já removida.
- [ ] **User-Agent da Melhor Envio:** mantido. A documentação oficial exige nome + e-mail de contato
  no cabeçalho, contrariando o plano ("sem e-mail"). Aguarda decisão do usuário.

## Status
- [x] Implementado na branch `company-profile` (worktree `../atelie-company-profile`), aguardando autorização para merge na `dev`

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
- [ ] Dados da empresa digitados uma única vez; frete e NF-e usam o mesmo cadastro.
- [ ] Dados existentes migrados automaticamente.
- [ ] Endpoint público não expõe IE, CPF nem endereço completo.
- [ ] E-mails e loja exibem os dados cadastrados (fallback atual quando vazio).
- [ ] Backend compila; testes novos e impactados verdes; typecheck/lint zerados.
- [ ] Specs, MASTER_INDEX e MEMORIA atualizados.

## Status
- [ ] Em andamento

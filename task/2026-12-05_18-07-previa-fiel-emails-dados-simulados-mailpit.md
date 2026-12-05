# Prévia fiel de e-mails + dados simulados + caixa de e-mails local (dev)

**Data de Criação:** 2026-12-05 18:07
**Agente:** Claude Code

## Objetivo

Permitir que o admin audite e edite os modelos de e-mail com uma prévia idêntica ao e-mail
enviado, preenchida com dados simulados realistas, alternando computador/celular, e enviar um
e-mail de teste para si mesmo. Em dev, todo e-mail é capturado por uma caixa local (Mailpit).

## Diagnóstico

- Editar template mostrava a versão salva (`GET /{id}/preview`), não a editada.
- Sem dados simulados: placeholders crus. Spec/DTO afirmavam "mock" (falso).
- Prévia ≠ envio: sem preheader, sem escape, sem assunto; bug `"{{"+key+"}}}"` em
  `EmailTemplateService.renderPreview`.
- iframe com `sandbox="allow-same-origin allow-scripts"`; sem visão celular.
- Dev sem captura de e-mail; não existe envio de teste.

## Especificação técnica

1. `EmailRenderPipeline` (application/service/marketing): substituição (assunto cru, corpo via
   `CommunicationService.toBodyValue`), logo/assinatura, descadastro com token, preheader,
   `renderLayout` 6 args → `RenderedEmail(subject, html, preheader, unsubscribeLink,
   unfilledPlaceholders, sizeBytes)`. `EmailService.sendEmail` passa a usá-lo (mesmo resultado).
2. `EmailSampleScenarioCatalog`: valores base para todas as chaves usadas em `renderBody`;
   cenários `default`, `long_name`, `malicious` para todos; `large_order`, `with_tracking`
   adicionais para tipos de pedido. Itens de pedido a partir de produtos ativos reais
   (`ProductGateway.findByActiveTrue`) com fallback fixo; `order_items` via builders reais.
3. `EmailPreviewService` + `EmailPreviewController` (`/api/marketing/email-preview`, ADMIN/EMPLOYEE):
   `GET /scenarios/{type}`, `POST /render`, `POST /send-test` (só para o e-mail do usuário logado,
   assunto `[TESTE]`, bloqueio de 30s por usuário). Endpoints antigos intactos (não alterar testes).
4. Dev: `mailpit` em `docker-compose.local.yml`; `app.mail.override.host/port` em
   `application-dev.yml`; `EmailService` usa override quando definido.
5. Dashboard: `EmailPreviewPanel` reescrito (prévia ao vivo com debounce, cenários,
   computador/celular, assunto + preheader, avisos de placeholders/tamanho, botão de teste,
   `sandbox=""`) e integrado em `EmailMarketingHub` (criar e editar).

## Arquivos

- Novos: `EmailRenderPipeline`, `RenderedEmail`, `EmailSampleScenarioCatalog`,
  `EmailPreviewService`, `EmailPreviewController`, DTOs de prévia, testes DDT correspondentes,
  `EmailPreviewPanel.test.tsx`.
- Alterados: `EmailService`, `application-dev.yml`, `docker-compose.local.yml`,
  `EmailPreviewPanel.tsx`, `EmailMarketingHub.tsx`, `docs/spec/marketing-email.md`, `docs/MEMORIA.md`.

## Critérios de aceitação

- HTML da prévia = HTML enviado para a mesma entrada (fora token de descadastro).
- Todo `AutomationType` com cada cenário renderiza o corpo padrão sem `{{{…}}}` restante.
- `send-test` só envia ao e-mail do usuário autenticado; CUSTOMER recebe 403.
- Typecheck/lint do dashboard sem erros; testes impactados verdes.

## Status

- [x] Concluída em 2026-12-05 — commits `af08f05f`, `2b2c1e34`, `6f42b6e7`, `1453cbfd`, `4362a9f7`, `dffc7a74`, `596ecc83`
- Backend: 194 testes impactados verdes (inclui auditoria de todos os tipos × cenários: 56 casos)
- Dashboard: typecheck + lint sem erros; jest 22/22 (EmailPreviewPanel, loadingMode, EmailMarketingHub)
- Desvio do plano: prévia nova em controlador/serviço próprios (`/api/marketing/email-preview`) para não
  alterar testes existentes; endpoints legados intactos. Desktop = 700px (600px ativaria o layout mobile).
- Ambiente: instalado `@unrs/resolver-binding-linux-x64-gnu` (+ win32 recolocado) com `--no-save` para o
  Jest rodar no WSL; package.json/lock inalterados.
- `pre-push.sh` não executado (a pedido do usuário)
- Pendente (manual): subir Mailpit, editar template e clicar "Enviar teste para meu e-mail"

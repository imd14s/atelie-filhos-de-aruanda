# Remover hardcode e mocks de templates de email

**Data de Criação:** 2026-07-28 18:51
**Agente:** opencode (deepseek-v4-flash-free)

## Objetivo

Eliminar todo valor mock/hardcoded nos templates de email que pode gerar envios com dados
incorretos (ex: "Olá, Administrator!"), e substituir URLs antigas por https://mundodearuanda.com.br.

## Diagnóstico — Causa Raiz do "Olá, Administrator!"

O nome "Administrator" chegou ao email do admin por esta cadeia:

1. `UserApplicationService.syncAdminUser()` (linha 43) cria o admin com `name("Administrator")`
2. Admin se inscreveu na newsletter via `POST /api/newsletter/subscriptions` (endpoint autenticado)
3. `NewsletterService.subscribe(email)` → `userGateway.findByEmail(email)` → encontra o próprio admin → `subscriberName = user.getName() = "Administrator"`
4. `EmailContext.forNewsletter("Administrator")` → `contextMap.put("name", "Administrator")`
5. `CommunicationService.sendAutomation()` substitui `{{{name}}}` no template → "Administrator"
6. Template no banco (salvo pelo dashboard) provavelmente não tem `{{{name}}}` mas sim "Administrator" hardcoded porque o `getDefaultContentForType()` injetou dados mock (primeiro admin).

**Problema real:** `getPreviewContext()` é usado em:
- `getDefaultContentForType()` → chamado pelo dashboard ao criar template novo → usa admin como "cliente mock" → pode injetar "Administrator" no template antes de salvar no banco
- `renderDraft()` → chamado pelo preview-draft → injeta admin como mock
- `renderPreview()` → chamado pelo preview → injeta admin como mock

## Escopo

### 1. BACKEND — Remover `EmailTemplateService.getPreviewContext()` (linhas 212-370)

Este método inteiro será removido. Consequentemente:
- `getDefaultContentForType()` — precisa ser refatorado para não usar previewContext. Deve retornar o HTML puro do `renderBody()` sem substituições de placeholder, já que o dashboard vai mostrar `{{{placeholder}}}` para o usuário editar.
- `renderDraft()` — precisa ser refatorado para não usar previewContext. O conteúdo já tem placeholders que serão substituídos no envio real.
- `renderPreview()` — também precisa ser refatorado. Opção: receber contexto real do dashboard, ou substituir com placeholders visíveis.

### 2. BACKEND — URL fixa incorreta em `EmailTemplateService`

Onde tem `"https://ateliefilhosdearuanda.com.br"` substituir pela config `app.frontend-url`:
- Linha 127: `frontendUrl` fallback
- Linha 186: `frontendUrl` fallback
- Linha 237: `resetLink` hardcoded
- Linha 291: `checkout_link` hardcoded
- Linha 314: `product_link` hardcoded

### 3. BACKEND — Email de suporte correto

`EmailTemplateRenderer.java` linha 819-821: email `mundodearuanda@gmail.com` já está correto.

### 4. DASHBOARD — Remover `MOCK_TEMPLATE_HTML` e botão "Carregar Exemplo"

`EmailMarketingHub.tsx` linhas 415-491:
- `MOCK_TEMPLATE_HTML` (linhas 415-487) — HTML completo com valores mock de pedido
- `handleLoadMockTemplate()` (linhas 489-491) — botão que injeta o mock no editor

### 5. DASHBOARD — URL fixa incorreta

`EmailMarketingHub.tsx`:
- Linha 183: `storeUrl: 'https://www.atelie.com.br'`
- Linha 668: `storeUrl: 'https://www.atelie.com.br'`
- Linha 1825: placeholder `"contato@atelie.com.br"`

`SignaturesPage.tsx`:
- Linha 35: `storeUrl: 'https://www.atelie.com.br'`
- Linha 76: `storeUrl: 'https://www.atelie.com.br'`

### 6. DASHBOARD — SIGN TEST `EmailMarketingHub.test.tsx`

Linha 131: `storeUrl: 'https://www.atelie.com.br'` — precisa ser atualizada para match.

### 7. BACKEND — Bootstrap admin user com nome "Administrator"

`UserApplicationService.java` linha 43: `name("Administrator")` — manter? Este é o nome do admin no bootstrap, não é mock de template. O problema é que o admin usou o próprio email na newsletter. Isso não é bug do template, é comportamento esperado.

### 8. BACKEND — `ValidMediaUrlValidator.java` (não relacionado a email)

Linhas 16, 36: domínios permitidos mencionam `ateliefilhosdearuanda.com.br` — fora do escopo de email, mas pode ser alinhado depois.

### 9. BACKEND — `ShippingAutomationService.java` (não relacionado a email)

Linha 102: `contato@ateliefilhosdearuanda.com.br` — fora do escopo.

## Arquivos Afetados

- `backend/.../EmailTemplateService.java` — remover getPreviewContext, refatorar getDefaultContentForType, renderDraft, renderPreview
- `backend/.../EmailTemplateServiceTest.java` — se testa getPreviewContext
- `dashboard/src/pages/marketing/EmailMarketingHub.tsx` — remover MOCK_TEMPLATE_HTML + handleLoadMockTemplate + corrigir URLs
- `dashboard/src/pages/marketing/EmailMarketingHub.test.tsx` — corrigir URL mock
- `dashboard/src/pages/marketing/SignaturesPage.tsx` — corrigir URLs fixas

## Critérios de Aceitação

1. `getPreviewContext()` removido — nenhum método chama ou referencia
2. `getDefaultContentForType()` retorna HTML puro de `renderBody()` com `{{{placeholder}}}` intactos
3. `renderDraft()` substitui apenas placeholders padrão (unsubscribe, logo, etc.) não mocka nomes
4. Dashboard não tem mais botão "Carregar Exemplo" com HTML mock
5. Todas URLs `https://ateliefilhosdearuanda.com.br` substituídas pela config dinâmica
6. Todas URLs `https://www.atelie.com.br` substituídas por `https://mundodearuanda.com.br`
7. `mvn compile -q` → OK
8. Testes passando

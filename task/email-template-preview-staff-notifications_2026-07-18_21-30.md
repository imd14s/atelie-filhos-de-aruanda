# Email System Fix: Template Preview + Staff Notifications

**Data de Criação:** 2026-07-18 21:30
**Última Atualização:** 2026-07-18 22:00
**Agente:** backend-clean-arch-guard + ui-ux-engineering
**Status:** PROBLEMA 1 IMPLEMENTADO | PROBLEMA 2 INVESTIGADO

## Objetivo da Task

Corrigir dois problemas no sistema de email do Ateliê Filhos de Aruanda:
1. **Dashboard não exibe templates com formatação visual (brand card)** — precisa de endpoint de preview + componente de renderização
2. **Staff não recebe emails** — rastrear e corrigir falhas nos gatilhos de notificação para equipe

---

## Problema 1: Preview de Template no Dashboard ✅ IMPLEMENTADO

### Solução Implementada

**Backend:**
- `EmailTemplateController.java` — novo endpoint `GET /api/marketing/email-templates/{id}/preview`
  - Produces `text/html`
  - Chama `EmailTemplateService.renderPreview()`
- `EmailTemplateService.java` — novo método `renderPreview(templateId, context)`
  - Substitui placeholders com valores de exemplo (sample context por AutomationType)
  - Chama `EmailTemplateRenderer.renderLayout()` para envolver conteúdo com brand card
  - Injeta `DynamicConfigService` e `EmailSignatureService`

**Frontend (Dashboard):**
- `EmailTemplatesPage.tsx` — adicionada seção de preview
  - Botão "Ver como Cliente" que carrega preview via endpoint
  - Iframe com `srcDoc` para renderizar HTML com brand card
  - Altura máxima de 400px com scroll

### Validação
- Backend compila: `mvn clean compile` ✅
- Checkstyle: ✅
- Tests Email*: 189 passing ✅
- Dashboard typecheck: ✅
- Dashboard lint (EmailTemplatesPage): ✅

### Pendente
- EmailMarketingHub.tsx ainda não tem preview (pode ser adicionado futuramente)
  - A página EmailTemplatesPage.tsx já tem a funcionalidade

---

## Problema 2: Staff Notifications Não Funcionam 🔍 INVESTIGADO

### Cadeia de Fluxo

```
OrderService.notifyStaff(ORDER_PLACED)
  → StaffNotificationService.notifyStaff(type, context)
    → repository.findByEventTypeAndEnabled(type, true)
    → userRepository.findById(userId)
    → CommunicationService.sendAutomation(STAFF_ORDER_PLACED, email, context)
```

### Causas Identificadas

1. **`staff_notification_config` vazia** — `findByEventTypeAndEnabled()` retorna lista vazia → nenhum email enviado
   - A tabela não tem dados porque nunca foi populada
   - O admin precisa configurar via `StaffNotificationsPage.tsx` e salvar

2. **SMTP não configurado** — `EmailConfigService.getConfig()` retorna null se `email_configs` vazia
   - Credenciais SMTP (`spring.mail.username`, `spring.mail.password`) precisam estar no `.env`
   - Endpoint `POST /api/marketing/email-settings` configura host/port/sender no banco

3. **Fallback de templates existe** — `CommunicationService.getDefaultTemplate()` tem cases para `STAFF_ORDER_PLACED`, `STAFF_ORDER_CANCELLED`, `STAFF_BLOG_COMMENT`, `STAFF_PRODUCT_REVIEW`, `ADMIN_NEW_CONTACT`
   - Templates customizados NÃO são prerequisite para envio

### Fluxo de Código Verificado (OK)
- ✅ `StaffNotificationService.notifyStaff()` — mapeia `StaffNotificationType → AutomationType`
- ✅ `CommunicationService.sendAutomation()` — usa fallback se template customizado não existe
- ✅ `EmailQueueService.save()` — publica evento `EmailCreatedEvent`
- ✅ `EmailEventListener.onEmailCreated()` — tenta envio assíncrono
- ✅ `EmailService.sendEmail()` — usa `EmailTemplateRenderer.renderLayout()`

### Para Funcionar
1. Admin acessa `/settings/staff-notifications`
2. Seleciona usuário ADMIN/EMPLOYEE
3. Habilita gatilhos desejados (ORDER_PLACED, NEW_BLOG_COMMENT, etc.)
4. Salva → dados são persistidos em `staff_notification_config`
5. Quando evento ocorre, `notifyStaff()` encontra configs habilitadas e envia email

---

## Commits Realizados

1. `861a3a28` - feat(email): add preview endpoint to render templates with brand card
2. `887cdea5` - fix(email): remove unused X import from EmailTemplatesPage

---

## Critérios de Aceitação

| Critério | Status |
|----------|--------|
| Endpoint de preview retorna HTML com brand card | ✅ |
| Dashboard exibe preview visual ao selecionar template | ✅ |
| Staff notifications disparam emails quando há config ativa | 🔍 (código OK, depende de configuração) |
| Backend compila sem erros | ✅ |
| Dashboard typecheck e lint limpos | ✅ |

---

## Notas

- O preview endpoint usa sample context com valores genéricos para cada AutomationType
- Para visualização mais precisa, o admin pode passar parâmetros via query string (ex: `?customer_name=João`)
# Email System Fix: Template Preview + Staff Notifications

**Data de Criação:** 2026-07-18 21:30
**Agente:** backend-clean-arch-guard + ui-ux-engineering

## Objetivo da Task

Corrigir dois problemas no sistema de email do Ateliê Filhos de Aruanda:
1. **Dashboard não exibe templates com formatação visual (brand card)** — precisa de endpoint de preview + componente de renderização
2. **Staff não recebe emails** — rastrear e corrigir falhas nos gatilhos de notificação para equipe

---

## Problema 1: Preview de Template no Dashboard

### Análise

O dashboard exibe o HTML cru do template via `RichTextEditor` (componente de edição WYSIWYG). O brand card com header/footer/cores/fontes **só é aplicado no momento do envio real** (`EmailService.java:100` → `EmailTemplateRenderer.renderLayout()`).

**Falta:** Endpoint `GET /api/marketing/email-templates/{id}/preview` que retorne o HTML completo com brand card aplicado, e um componente visual no dashboard para exibi-lo.

### Arquivos a Modificar

- `backend/.../api/marketing/EmailTemplateController.java` — adicionar endpoint de preview
- `backend/.../application/service/marketing/EmailTemplateService.java` — adicionar método de preview
- `dashboard/src/pages/marketing/EmailTemplatesPage.tsx` — adicionar seção de preview visual
- `dashboard/src/pages/marketing/EmailMarketingHub.tsx` — adicionar preview na aba de automações

### Especificação Técnica

1. **Backend endpoint:** `GET /api/marketing/email-templates/{id}/preview`
   - Parâmetros opcionais: `recipient` (substitui placeholders como `{{{customer_name}}}`)
   - Retorna HTML completo com brand card (`EmailTemplateRenderer.renderLayout`)
   - Content-Type: `text/html`
   - Não requer autenticação especial (é apenas preview interno)

2. **Dashboard:** Adicionar iframe ou div com `dangerouslySetInnerHTML` para visualizar o email renderizado

---

## Problema 2: Staff Notifications Não Funcionam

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
2. **SMTP não configurado** — `EmailConfigService.getConfig()` retorna null ou `spring.mail.username/password` ausentes no .env
3. **O fallback de templates staff existe** — `CommunicationService.getDefaultTemplate()` tem cases para `STAFF_ORDER_PLACED`, etc. Templates customizados não são prerequisite

### Arquivos a Verificar/Corrigir

- `backend/.../infrastructure/persistence/notification/StaffNotificationRepositoryImpl.java` — verificar se há dados inicializados
- `dashboard/src/pages/settings/StaffNotificationsPage.tsx` — funcionalmente correto, depende de dados existentes
- `backend/.../api/marketing/EmailConfigController.java` — endpoint para configurar SMTP
- `.env` — verificar variáveis `spring.mail.username` e `spring.mail.password`

### Validações Obrigatórias

1. GET `/api/admin/staff-notifications/users` retorna usuários ADMIN/EMPLOYEE
2. GET `/api/admin/staff-notifications/{userId}` retorna configurações
3. POST para criar StaffNotificationConfig (via updateConfigs)
4. SMTP configurado em `email_configs` + credenciais no `.env`

---

## Critérios de Aceitação

1. Endpoint de preview retorna HTML com brand card (cores, logo, footer unsubscribe)
2. Dashboard exibe preview visual ao selecionar template
3. Staff notifications disparam emails quando há config ativa na tabela `staff_notification_config`
4. EmailQueue contém entradas para eventos de staff quando pedidos são criados
5. Backend compila sem erros (`mvn clean compile`)
6. Dashboard typecheck e lint limpos
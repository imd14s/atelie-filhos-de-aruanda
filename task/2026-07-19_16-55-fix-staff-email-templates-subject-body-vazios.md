# Correção: Staff Email Templates com Subject e Body Vazios

**Data de Criação:** 2026-07-19 16:55
**Agente:** OpenCode

## Objetivo

Corrigir os templates de e-mail para notificações da equipe (staff) que estão sendo exibidos sem tipo de automação, assunto e corpo do e-mail na seção "Templates de E-mail" do hub de marketing (`/marketing/email`).

## Arquivos a Modificar

1. **`dashboard/src/pages/marketing/EmailMarketingHub.tsx`** — Adicionar `DEFAULT_TEMPLATES` para staff, completar `AUTOMATION_TYPES` com tipos faltantes, e permitir edição/criação de template staff na aba Automações

## Problemas Identificados

### 1. DEFAULT_TEMPLATES sem entradas staff
O objeto `DEFAULT_TEMPLATES` (linha 107) não possui entradas para:
- `ADMIN_NEW_CONTACT`
- `STAFF_ORDER_PLACED`
- `STAFF_ORDER_CANCELLED`
- `STAFF_BLOG_COMMENT`
- `STAFF_PRODUCT_REVIEW`

### 2. Interface bloqueada na aba Automações
Staff types são renderizados como linha apenas informativa ("Template de Segurança Fixo") com botão que redireciona para `/marketing/staff-notifications` — não permitem selecionar/criar template.

### 3. AUTOMATION_TYPES incompleto
Backend `AutomationType` enum tem 10 tipos staff; frontend só declara 5. Faltam:
- `STAFF_ORDER_PAYMENT_CONFIRMED`
- `STAFF_ORDER_SHIPPED`
- `STAFF_ORDER_OUT_FOR_DELIVERY`
- `STAFF_ORDER_DELIVERED`

## Especificação Técnica

### 1. Adicionar DEFAULT_TEMPLATES staff
Adicionar entradas no objeto `DEFAULT_TEMPLATES` para cada tipo staff, com subject e content padrão para notificações internas da equipe (tom informativo, sem placeholders de cliente).

### 2. Completar AUTOMATION_TYPES
Adicionar os 4 tipos faltantes: `STAFF_ORDER_PAYMENT_CONFIRMED`, `STAFF_ORDER_SHIPPED`, `STAFF_ORDER_OUT_FOR_DELIVERY`, `STAFF_ORDER_DELIVERED` com `isStaff: true`.

### 3. Unificar tratamento na aba Automações
Remover a renderização especial para `isStaffType` na tabela de automações. Staff types devem ter o mesmo comportamento que não-staff: dropdown de seleção de template, indicador de assinatura, status, e botão "EDITAR TEMPLATE" / "CRIAR NOVO".

Quando não há template selecionado, o "CRIAR NOVO" deve usar `DEFAULT_TEMPLATES[type.id]` para preencher subject e content.

## Critérios de Aceitação

- [ ] `npm run typecheck` passa sem erros no dashboard
- [ ] `npm run lint` passa sem erros no dashboard
- [ ] Staff types na aba Automações exibem dropdown de seleção de template
- [ ] "CRIAR NOVO" para staff preenche subject e body com defaults
- [ ] 4 novos tipos staff aparecem na lista de automações
- [ ] Testes `EmailMarketingHub.test.tsx` continuam passando

# Fix — Ícones sociais quebrados nos e-mails + auditoria do sistema de e-mail

**Data de Criação:** 2026-12-05 16:51
**Agente:** Claude Code

## Objetivo

Fazer os ícones das redes sociais aparecerem em todos os clientes de e-mail (Gmail, Outlook,
Yahoo) e corrigir os demais defeitos encontrados na auditoria do sistema de e-mail.

## Causa raiz dos ícones

`EmailTemplateRenderer.buildSocialLinksRow` usava `<img src="data:image/svg+xml;utf8,...">`.
Gmail/Outlook/Yahoo bloqueiam imagens data-URI e SVG. Além disso os glifos estavam errados
(TikTok = nota musical, Mercado Livre = sacola). O teste `SOC01` exigia o data-URI (autorizado
pelo usuário a alterar).

## Arquivos a modificar

- `store/public/images/email/{instagram,tiktok,youtube,mercadolivre}.png` (novos)
- `backend/.../marketing/EmailTemplateRenderer.java`
- `backend/.../marketing/CommunicationService.java`
- `backend/.../marketing/PriceDropNotificationService.java`
- `backend/.../marketing/EmailService.java`
- `backend/.../marketing/EmailSignatureService.java`
- `backend/src/test/.../marketing/EmailTemplateRendererDDTTest.java` (SOC01 — autorizado)
- Novos testes DDT para escape de placeholders
- `docs/spec/marketing-email.md`, `docs/MEMORIA.md`

## Especificação

1. PNGs dourados `#C9A24D`, 40×40 transparente, exibidos 20×20; `src` absoluto
   `{frontendUrl}/images/email/<nome>.png`.
2. Placeholders do corpo passam por `escapeHtml`, exceto chaves de HTML gerado pelo sistema
   (`order_items`). Assunto não é escapado (texto puro).
3. Link de descadastro com e-mail codificado (`URLEncoder`).
4. Campos da assinatura escapados.
5. Copyright com ano corrente.
6. Item sem foto usa `{frontendUrl}/images/default.png`.

## Critérios de aceitação

- Nenhum e-mail contém `data:image`.
- Valores digitados pelo cliente com `<a>`/`<script>` chegam escapados.
- `mvn clean compile` e `mvn test` verdes; `pre-push.sh` verde.

## Status

- [x] Concluída em 2026-12-05 — commits `936820ed`, `8ac89e32`, `aba448ab`, `be226357`, `c68d305e`
- Testes impactados: 73/73 passando (EmailRenderingSafetyDDTTest, EmailTemplateRendererDDTTest,
  EmailTemplateRendererAlertsDDTTest, EmailSignatureServiceTest, EmailTemplateServiceTest,
  EmailSystemDDTTest, CommunicationServiceDDTTest, PriceDropNotificationServiceTest)
- `pre-push.sh` não executado nesta entrega (a pedido do usuário)
- Pendente: deploy da loja (PNGs) + backend; enviar e-mail de teste para Gmail/Outlook

# Texto de prévia (preheader) editável nos e-mails

**Data de Criação:** 2026-12-07 21:00
**Agente:** Claude Code (Opus 5.5)

## Objetivo
Hoje o texto que aparece na caixa de entrada abaixo do assunto ("Como aparece na caixa de entrada") é
gerado sozinho: os primeiros 120 caracteres do corpo. O admin não consegue escrevê-lo. Criar o campo
opcional **"Texto de prévia"** nos modelos de automação e nas campanhas. Vazio = comportamento atual.

## Especificação técnica
1. Migration `V25__email_preheader.sql`: coluna `preheader VARCHAR(200)` nula em `email_templates`,
   `email_campaigns` e `email_queue` (a fila carrega o texto já com variáveis substituídas até o envio).
2. Domínio/entidades/mappers/DTOs (`EmailTemplate`, `EmailCampaign`, `EmailQueue`, requests e
   responses): novo campo `preheader` (opcional, máx. 150 caracteres, validado na borda).
3. `EmailRenderPipeline.render/renderFinal`: novo parâmetro `preheader`; aceita `{{variáveis}}`
   como o assunto; em branco → `extractPreheader(body)` (regra atual).
4. `EmailTemplateRenderer.buildPreheader`: após texto escrito pelo admin, completar com
   `&#847;&zwnj;&nbsp;` repetidos para o Gmail/Outlook não emendarem o começo do corpo na prévia.
5. `CommunicationService`, `SubscriptionService`, `EmailCampaignService`: substituir variáveis no
   preheader do modelo/campanha e gravá-lo na fila. `EmailService.sendEmail` repassa ao pipeline.
6. `EmailPreviewService` + `/render`: recebe `preheader` do rascunho em edição.
7. Painel (`EmailMarketingHub`): campo "Texto de prévia (opcional)" logo abaixo do assunto nos
   editores de modelo e campanha, com contador (recomendado 40–100 caracteres) e dica; a prévia
   atualiza ao vivo.

## Testes
- Novos DDT: pipeline (texto escrito, vazio → extraído, variáveis, escape HTML, limite), renderer
  (enchimento após o texto), integração dos endpoints (salvar/ler modelo e campanha).
- Painel: teste do campo no editor e na prévia.
- Testes existentes: nenhum precisou mudar (assinaturas antigas mantidas como sobrecargas).
- Extra: a página antiga `/marketing/campaigns` também ganhou o campo, para não apagar o texto ao editar.

## Critérios de aceitação
- [x] Admin escreve o texto de prévia no modelo e na campanha; prévia mostra o texto.
- [x] E-mail enviado usa o texto escrito; sem texto, continua o automático.
- [x] Variáveis (`{{nome}}`) funcionam no texto de prévia.
- [x] Backend compila; 694 testes de e-mail/marketing/arquitetura verdes (nenhum teste existente alterado); V25 validada no PostgreSQL; painel com tipos e lint zerados.
- [x] `docs/spec/marketing-email.md` (seção 11) e MEMORIA atualizados.

## Status
- [x] Aprovado (campo opcional; automações e campanhas) — branch `email-preheader`
- [x] Implementado e validado (2026-12-07)
- [x] Merge na `dev` (2026-12-07), worktree e branch removidos

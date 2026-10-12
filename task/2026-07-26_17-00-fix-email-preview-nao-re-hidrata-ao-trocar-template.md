# Fix: Preview de Email não Re-hidrata ao Trocar Template

**Data de Criação:** 2026-07-26 17:00
**Agente:** opencode

## Objetivo

Corrigir o iframe de preview no EmailMarketingHub (aba Design → Templates) que não atualiza o HTML quando o usuário clica em um template diferente na lista lateral.

## Arquivos Modificados

1. `dashboard/src/pages/marketing/EmailMarketingHub.tsx` — adicionar `useEffect` gatilho

## Especificação Técnica

### Problema

No `EmailMarketingHub.tsx`, o preview de email (`loadPreview`) só é chamado quando o usuário clica no botão "Ver como Cliente". Não existe um `useEffect` que escute mudanças em `editingTemplate?.id` para re-carregar o preview automaticamente quando o usuário seleciona outro template.

O componente irmão `EmailTemplatesPage.tsx` já possui esse `useEffect` (linhas 50-54), mas o `EmailMarketingHub.tsx` foi construído com o mesmo padrão de UI e esqueceu de portar o hook.

### Causa Raiz

- `loadPreview` só é chamado em **click do botão** (linha 1440)
- Nenhum `useEffect` escuta `editingTemplate?.id`
- Ao clicar em template B na lista (`setEditingTemplate(_templateItem)` em linha 1270), o estado `previewHtml` nunca é atualizado

### Correção

Inserir o seguinte trecho entre os effects existentes (linha 1095, após o useEffect de data loading) e antes dos renders:

```typescript
useEffect(() => {
    if (showPreview && editingTemplate) {
        loadPreview();
    }
}, [editingTemplate?.id, showPreview]); // eslint-disable-line react-hooks/exhaustive-deps
```

### Validação

- `npm run typecheck` (dashboard)
- `npm run lint` (dashboard)
- `npx jest --testPathIgnorePatterns='/tests-e2e/' EmailMarketingHub`
- `pre-push.sh`

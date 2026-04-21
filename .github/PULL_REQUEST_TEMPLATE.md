## 🛡️ Checklist de Validação Pré-Push

Antes de solicitar este PR, certifique-se de que:

### Validações Locais
- [ ] Executei `./pre-push.sh` localmente e passou em todos os checks
- [ ] Typecheck passou sem erros (frontend e dashboard-admin)
- [ ] Lint passou sem erros (warnings são permitidos)
- [ ] Build de produção foi gerado com sucesso
- [ ] Testes unitários passaram

### Backend
- [ ] Código Java compilado sem erros
- [ ] Testes do backend passaram
- [ ] Checkstyle passou (ou warnings documentados)

### Frontend Loja
- [ ] TypeScript typecheck passou
- [ ] ESLint passou sem erros
- [ ] Build de produção gerado

### Dashboard Admin
- [ ] TypeScript typecheck passou
- [ ] ESLint passou sem erros
- [ ] Build de produção gerado

### Segurança
- [ ] npm audit não encontrou vulnerabilidades críticas
- [ ] Nenhuma credencial ou segredo foi commitado

---

## 📝 Descrição das Mudanças

<!-- Descreva o que foi alterado e por quê -->

## 🧪 Como Testar

<!-- Passos para testar as mudanças -->

## 📸 Screenshots (se aplicável)

<!-- Adicione screenshots antes/depois se for mudança de UI -->

## ⚠️ Breaking Changes

<!-- Liste qualquer breaking change -->

- [ ] Não há breaking changes
- [ ] Há breaking changes (descreva abaixo)

<!-- Se sim, descreva: -->

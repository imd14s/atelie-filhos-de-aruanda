# 🛡️ Diretrizes de Code Review & Validação

## Visão Geral do Pipeline de Validação

Este repositório utiliza um sistema de validação em camadas para garantir a qualidade do código antes do push.

### 🔒 Camada 1: Git Hook Local (pre-push)

**Onde:** `.git/hooks/pre-push`
**Quando:** Automaticamente antes de cada `git push`
**O que valida:**
- ✅ Backend: Compilação, Testes, Checkstyle
- ✅ Frontend: Typecheck, Lint, Build
- ✅ Dashboard Admin: Typecheck, Lint, Build

**Como funciona:**
```bash
# O hook é acionado automaticamente
git push origin feature-branch

# Se falhar, o push é bloqueado e erros são logados em guardian-error.log
```

### 🚀 Camada 2: CI/CD (GitHub Actions)

**Onde:** `.github/workflows/ci-cd.yml`
**Quando:** No push para `main`, `master`, `develop` e em Pull Requests
**Jobs:**
1. **validate**: Typecheck + Lint (strict mode)
2. **build**: Build de produção
3. **security**: Auditoria de dependências

### 📋 Níveis de Validação

#### TypeScript (Typecheck)
- **Nível:** OBRIGATÓRIO - Zero tolerância
- **Falha:** Bloqueia o push
- **Correção:** Corrija todos os erros de tipo antes de pushar

#### ESLint
- **Nível:** ALTA PRIORIDADE
- **Erros:** Bloqueiam o push
- **Warnings:** Permitidos (mas devem ser resolvidos)
- **Parsing errors:** Crítico - bloqueia imediatamente

#### Build
- **Nível:** OBRIGATÓRIO
- **Requisito:** Build de produção deve passar sem erros

### 🛠️ Comandos Manuais

```bash
# Rodar validação completa localmente
./pre-push.sh

# Apenas typecheck
cd frontend && npm run typecheck
cd dashboard-admin && npm run typecheck

# Apenas lint
cd frontend && npm run lint
cd dashboard-admin && npm run lint

# Build
cd frontend && npm run build
cd dashboard-admin && npm run build
```

### 🔧 Troubleshooting

#### "Typecheck failed"
- Verifique tipos de variáveis e retornos de função
- Use type assertions com moderação (`as Type`)
- Evite `any` - use tipos específicos ou interfaces

#### "Lint failed with errors"
- Erros de parsing: Verifique sintaxe JSX/TSX
- Imports não usados: Remova ou use as variáveis
- Tipos `any`: Substitua por tipos específicos

#### "Build failed"
- Verifique imports quebrados
- Valide assets estáticos (imagens, fonts)
- Confirme variáveis de ambiente

### 📊 Métricas de Qualidade

Alvo para cada push:
- Typecheck: ✅ 100% aprovado
- Lint Errors: ❌ 0 (zero tolerância)
- Lint Warnings: ⚠️ Minimizar
- Build: ✅ Sucesso

### 🎯 Boas Práticas

1. **Sempre** rode `./pre-push.sh` antes de pushar
2. **Nunca** ignore erros do typecheck
3. **Minimize** warnings do lint
4. **Documente** tipos complexos com JSDoc
5. **Teste** localmente antes de submeter PR

### 📚 Links Úteis

- [TypeScript Handbook](https://www.typescriptlang.org/docs/)
- [ESLint Rules](https://eslint.org/docs/rules/)
- [React Best Practices](https://react.dev/learn)

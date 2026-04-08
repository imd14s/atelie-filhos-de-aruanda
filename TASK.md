# 🔴 TASK.md - Auditoria Completa de Testes E2E

## 📊 Resumo da Execução

| Métrica | Valor |
|---------|-------|
| Total Testes | 66 |
| Executados | 27+ (auth, catalog, orders) |
| Falhas | ~25+ |
| Taxa Falha | ~93% |

---

## 🚨 PROBLEMAS IDENTIFICADOS (Por Categoria)

### Categoria 1: Testes - Placeholders Incorretos (CRÍTICO)

| Arquivo | Problema | Correção Necessária |
|---------|----------|---------------------|
| `auth.spec.ts` | Usa `/E-mail/i` mas placeholder real é "admin@atelie.com" | Usar `getByPlaceholder("admin@atelie.com")` |
| `auth.spec.ts` | Usa `/Senha/i` mas placeholder real é "••••••" | Usar `getByPlaceholder("••••••")` |
| `catalog.spec.ts` | Mesmo problema de placeholders | Padronizar com auth.spec.ts |
| `orders.spec.ts` | Mesmo problema de placeholders | Padronizar com auth.spec.ts |

### Categoria 2: Login não redireciona (CRÍTICO)

| Problema | Causa | Arquivo Afetado |
|----------|-------|-----------------|
| Login com credenciais válidas não redireciona | Backend retorna 401 ou não salva token corretamente | `auth.spec.ts:82` |

### Categoria 3: Mensagens de erro não aparecem (ALTO)

| Teste | Problema | Solução |
|-------|----------|---------|
| T02 | Esperado "Caminho errado\|Inválido" mas não aparece | Verificar se toast aparece |
| T03, T04 | Validação frontend não funciona | Implementar validação no LoginPage |

---

## 📋 TAREFAS PARA AGENTES PARALELOS

### 🔴 AGENTE 1: Corrigir Testes E2E - Placeholders

**Arquivos:** `tests-e2e/auth.spec.ts`, `catalog.spec.ts`, `orders.spec.ts`, `configs.spec.ts`, `marketing-content.spec.ts`

**Descrição:** Corrigir todos os arquivos de teste para usar os placeholders corretos do frontend português.

**Correções específicas:**
- [ ] `auth.spec.ts` - Linha 66-67: Mudar placeholders para textos reais
- [ ] `catalog.spec.ts` - Linha 79-80: Mesmo ajuste
- [ ] `orders.spec.ts` - Linha 79-80: Mesmo ajuste
- [ ] `configs.spec.ts`: Verificar placeholders
- [ ] `marketing-content.spec.ts`: Verificar placeholders

---

### 🔴 AGENTE 2: Corrigir AuthContext e LoginPage

**Arquivos:** `src/context/AuthContext.tsx`, `src/pages/auth/LoginPage.tsx`, `src/api/axios.ts`

**Descrição:** Corrigir o fluxo de login para que o token seja armazenado corretamente e o redirecionamento funcione.

**Correções específicas:**
- [ ] Verificar se `/auth/login` retorna token corretamente
- [ ] Verificar se token é armazenado em cookie/localStorage
- [ ] Verificar se AuthContext valida o token corretamente
- [ ] Implementar logout no DashboardLayout

---

### 🔴 AGENTE 3: Implementar Validações Frontend

**Arquivos:** `src/pages/auth/LoginPage.tsx`

**Descrição:** Implementar validações de frontend para email/senha vazios conforme esperado pelos testes T03 e T04.

**Correções específicas:**
- [ ] Adicionar validação: campo email obrigatório
- [ ] Adicionar validação: campo senha obrigatório
- [ ] Exibir mensagens de erro conforme esperado pelos testes

---

### 🟡 AGENTE 4: Corrigir /api/health Backend

**Arquivo:** `backend/src/main/java/com/atelie/ecommerce/api/health/HealthController.java`

**Descrição:** O endpoint `/api/health` retorna 500 quando não tem Accept header.

**Correção:**
- [ ] Adicionar fallback ou usar `@GetMapping` com `produces = MediaType.ALL_VALUE`

---

### 🟢 AGENTE 5: Unit Tests

**Arquivos:** `src/**/*.test.tsx`

**Descrição:** Verificar e atualizar unit tests conforme necessidade.

---

## ✅ Checklist Pré-Execução

- [ ] Backend rodando na porta 8000
- [ ] Dashboard rodando na porta 3000
- [ ] PostgreSQL rodando na porta 5432
- [ ] Playwright configurado com webServer

---

## 📝 NOTAS

1. O playwright.config.ts agora tem `webServer` configurado - isso resolve problema de infraestrutura
2. Os testes estão bem estruturados (padrão DDT), só precisam de ajustes nos selectors
3. O maior problema atual é que o login não está salvando o token corretamente

---

*Gerado em: 2026-04-08*
*Auditoria: Testes E2E Dashboard Admin*
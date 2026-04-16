# 📋 PLANEJAMENTO: COBERTURA 100% TESTES E2E FRONTEND LOJA

## 🎯 OBJETIVO
Atingir 100% de cobertura de testes E2E no projeto frontend da loja, seguindo a metodologia DDT (Data-Driven Testing) e respeitando a hierarquia do projeto.

## 📊 DIAGNÓSTICO ATUAL

### Métricas de Cobertura
- **Páginas Totais:** 35
- **Componentes Totais:** 21
- **Testes E2E Existentes:** 284 casos de teste
- **Arquivos E2E:** 28 arquivos
- **Cobertura Atual de Páginas:** ~52% (17/35)
- **Cobertura Atual de Componentes:** ~48% (10/21)

### Lacunas Identificadas

#### Páginas Sem Testes Dedicados (18 páginas)
1. AboutPage - Página "Sobre"
2. EthicsPage - Página de Ética  
3. FAQPage - Perguntas Frequentes
4. ContactPage - Contato
5. TermsOfUsePage - Termos de Uso
6. ShippingPolicyPage - Política de Envio
7. ReturnsPolicyPage - Política de Devolução
8. SearchPage - Página de busca
9. CategoryPage - Página de categoria (parcial)
10. ProductPage - Página de produto (parcial)
11. ShopPage - Página da loja (parcial)
12. OrderDetailPage - Detalhe do pedido
13. BenefitsPage - Benefícios
14. VerifyNewsletter - Verificação newsletter
15. UnsubscribeNewsletter - Cancelar newsletter
16. CreatorHubPage - Hub do criador
17. AtelieSubscribePage - Página de assinaturas
18. SubscriptionDetailPage - Detalhe de assinatura

#### Componentes Sem Testes (11 componentes)
1. NavMenu - Navegação principal
2. Header - Cabeçalho
3. Footer - Rodapé
4. Hero - Hero section
5. SearchBar - Barra de busca
6. FilterSidebar - Filtros laterais
7. Breadcrumbs - Navegação secundária
8. EmptyState - Estados vazios
9. ReviewForm - Formulário de review
10. ReviewSection - Seção de reviews
11. ReviewSummary - Resumo de reviews

---

## 🏗️ DISTRIBUIÇÃO POR AGENTES (4 AGENTES)

### AGENTE 1: Autenticação & Páginas Institucionais
**Responsabilidade:** Testes de auth e páginas de conteúdo estático

#### Tarefas:
1. **auth-institutional.spec.ts** (NOVO ARQUIVO)
   - AboutPage (Sobre)
   - EthicsPage (Ética)
   - FAQPage (Perguntas Frequentes)
   - ContactPage (Contato)
   - TermsOfUsePage (Termos)

2. **auth-authentication.spec.ts** (EXPANDIR)
   - Adicionar 10 cenários DDT faltantes
   - Testes de password reset
   - Testes de OAuth (Google)

#### Matriz DDT - Exemplo (auth-institutional.spec.ts):
```typescript
const institutionalScenarios = [
  {
    page: 'about',
    url: '/about',
    expectedTitle: /sobre|about/i,
    expectedContent: /história|missao|valores/i,
    category: 'CF',
    securityLevel: 'LOW'
  },
  {
    page: 'ethics',
    url: '/ethics',
    expectedTitle: /ética|ethics/i,
    expectedContent: /transparência|compromisso/i,
    category: 'CF',
    securityLevel: 'LOW'
  },
  // ... mais 8 cenários
] as const;
```

#### Critérios de Aceite:
- [ ] 5 páginas institucionais cobertas
- [ ] 25 casos de teste DDT implementados
- [ ] Testes de acessibilidade por página
- [ ] Testes de SEO por página
- [ ] Todos testes passando

---

### AGENTE 2: Catálogo & Produtos (Core Business)
**Responsabilidade:** Páginas críticas de venda e descoberta

#### Tarefas:
1. **catalog-complete.spec.ts** (NOVO ARQUIVO)
   - CategoryPage (completo)
   - ShopPage (completo)
   - SearchPage (funcionalidades avançadas)

2. **product-detail.spec.ts** (NOVO ARQUIVO)
   - ProductPage (completo)
   - Variant selection
   - Gallery interactions
   - Reviews integration

3. **catalog-products.spec.ts** (EXPANDIR)
   - Adicionar testes de filtros avançados
   - Testes de ordenação múltipla
   - Testes de paginação

#### Matriz DDT - Exemplo (product-detail.spec.ts):
```typescript
const productScenarios = [
  {
    description: 'Selecionar variante atualiza preço',
    testType: 'variant-price',
    variant: 'P - Azul',
    expectedPrice: 'R$ 149,90',
    category: 'CF',
    securityLevel: 'LOW'
  },
  {
    description: 'XSS na descrição do produto',
    testType: 'xss-description',
    payload: '<script>alert(1)</script>',
    expectedResult: 'sanitized',
    category: 'SI',
    securityLevel: 'CRITICAL'
  },
  // ... mais 18 cenários
] as const;
```

#### Critérios de Aceite:
- [ ] 4 páginas de catálogo cobertas
- [ ] 50 casos de teste DDT implementados
- [ ] Testes de performance (LCP < 2.5s)
- [ ] Testes de segurança (XSS, injection)
- [ ] Testes de fallback (empty states)

---

### AGENTE 3: Checkout & Pagamentos (Fluxo Crítico)
**Responsabilidade:** Todo fluxo de compra e finalização

#### Tarefas:
1. **checkout-complete.spec.ts** (NOVO ARQUIVO)
   - OrderDetailPage
   - SubscriptionDetailPage
   - AtelieSubscribePage

2. **checkout-payment.spec.ts** (EXPANDIR)
   - Adicionar todos métodos de pagamento
   - Testes de fallback de pagamento
   - Testes de recuperação de erro

3. **cart-drawer.spec.ts** (EXPANDIR)
   - Testes de quantidade
   - Testes de cupons
   - Testes de frete

#### Matriz DDT - Exemplo (checkout-complete.spec.ts):
```typescript
const checkoutScenarios = [
  {
    description: 'Checkout com PIX gera QR Code',
    paymentMethod: 'pix',
    expectedResult: 'qr-code-displayed',
    category: 'CF',
    securityLevel: 'LOW'
  },
  {
    description: 'Checkout com cartão recusado',
    paymentMethod: 'credit_card',
    cardDeclined: true,
    expectedResult: 'error-message',
    category: 'FE',
    securityLevel: 'MEDIUM'
  },
  {
    description: 'Tentativa de manipular preço no checkout',
    payload: { price: -9999 },
    expectedResult: 'validation-error',
    category: 'SI',
    securityLevel: 'CRITICAL'
  },
  // ... mais 17 cenários
] as const;
```

#### Critérios de Aceite:
- [ ] 3 páginas de checkout cobertas
- [ ] 40 casos de teste DDT implementados
- [ ] Testes de todos métodos de pagamento
- [ ] Testes de segurança (price manipulation)
- [ ] Testes de resiliência (API errors)

---

### AGENTE 4: Componentes Críticos & Utilitários
**Responsabilidade:** Componentes reutilizáveis e funcionalidades transversais

#### Tarefas:
1. **components-critical.spec.ts** (NOVO ARQUIVO)
   - NavMenu (navegação)
   - Header (cabeçalho)
   - Footer (rodapé)
   - SearchBar (busca)
   - FilterSidebar (filtros)

2. **components-ux.spec.ts** (NOVO ARQUIVO)
   - EmptyState
   - ReviewForm
   - ReviewSection
   - ReviewSummary
   - Breadcrumbs

3. **user-profile.spec.ts** (EXPANDIR)
   - Adicionar testes de BenefitsPage
   - Testes de VerifyNewsletter
   - Testes de UnsubscribeNewsletter

#### Matriz DDT - Exemplo (components-critical.spec.ts):
```typescript
const componentScenarios = [
  {
    component: 'NavMenu',
    description: 'NavMenu renderiza links principais',
    testType: 'render',
    expectedLinks: ['Início', 'Loja', 'Categorias', 'Sobre'],
    category: 'CF',
    securityLevel: 'LOW'
  },
  {
    component: 'SearchBar',
    description: 'Busca com debounce funciona',
    testType: 'debounce',
    debounceMs: 300,
    category: 'BC',
    securityLevel: 'LOW'
  },
  {
    component: 'FilterSidebar',
    description: 'Filtros atualizam URL',
    testType: 'url-sync',
    category: 'CF',
    securityLevel: 'LOW'
  },
  // ... mais 17 cenários
] as const;
```

#### Critérios de Aceite:
- [ ] 11 componentes críticos cobertos
- [ ] 30 casos de teste DDT implementados
- [ ] Testes de responsividade (mobile/desktop)
- [ ] Testes de acessibilidade (WCAG 2.1)
- [ ] Testes de interação (keyboard nav)

---

## 📋 METODOLOGIA DDT OBRIGATÓRIA

### Estrutura de Cada Arquivo de Teste

```typescript
import { test, expect, Page } from '@playwright/test';

/**
 * @file <nome-do-teste>.spec.ts
 * @description E2E tests for <feature> following DDT pattern.
 * Backend: <caminho-do-controller>
 * Endpoints: <endpoints-relacionados>
 */

// 1. Interfaces e Tipos (DDT)
interface BaseScenario {
  description: string;
  expectedResult: 'success' | 'error' | 'empty' | 'timeout';
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  category: 'CF' | 'BC' | 'FE' | 'FI' | 'SI' | 'SA' | 'SD';
}

interface <Feature>Scenario extends BaseScenario {
  testType: string;
  // campos específicos
}

// 2. Matriz de Dados (DDT) - READONLY
const scenarios: readonly <Feature>Scenario[] = [
  {
    description: 'Caminho feliz',
    testType: 'happy-path',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'CF',
  },
  // ... mais cenários
] as const;

// 3. Testes
test.describe('<Feature> - E2E Tests', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    // setup
  });

  for (const scenario of scenarios) {
    test(`${scenario.category} - ${scenario.description}`, async ({ page }) => {
      // Implementação do teste
    });
  }
});
```

### Categorias de Teste (Legenda)

| Prefixo | Significado | Descrição |
|---------|-------------|-----------|
| [CF] | Caminho Feliz | Sucesso padrão do fluxo de negócio |
| [BC] | Boundary Case | Limites, fronteiras e valores extremos |
| [FE] | Falha de Domínio | Erros de regras de negócio e validações |
| [FI] | Falha de Infra | timeouts, falhas de conectividade/APIs |
| [SI] | Segurança - Injeção | Proteção contra SQLi, XSS, Scripting |
| [SA] | Segurança - Access | RBAC, Auth, Broken Access Control |
| [SD] | Segurança - Data | Proteção contra vazamento de dados sensíveis |

---

## 📅 CRONOGRAMA DE EXECUÇÃO

### Fase 1: Preparação (Dia 1)
- [ ] Revisar MAP_SPEC.md e ddt.md
- [ ] Configurar ambiente de testes
- [ ] Revisar testes existentes
- [ ] Criar estrutura de arquivos vazios

### Fase 2: Implementação (Dias 2-8)
- **Agente 1:** Dias 2-3 (Autenticação & Institucionais)
- **Agente 2:** Dias 3-5 (Catálogo & Produtos)
- **Agente 3:** Dias 4-6 (Checkout & Pagamentos)
- **Agente 4:** Dias 6-8 (Componentes & Utilitários)

### Fase 3: Validação (Dia 9)
- [ ] Executar todos testes E2E
- [ ] Corrigir falhas
- [ ] Validar cobertura
- [ ] Documentar gaps

### Fase 4: Otimização (Dia 10)
- [ ] Otimizar performance dos testes
- [ ] Adicionar testes de performance
- [ ] Revisar acessibilidade
- [ ] Atualizar documentação

---

## 🔧 RECURSOS NECESSÁRIOS

### Dependências
```json
{
  "@playwright/test": "^1.40.0",
  "dotenv": "^16.3.0"
}
```

### Configuração Playwright (playwright.config.ts)
```typescript
export default defineConfig({
  testDir: './tests-e2e',
  fullyParallel: true,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 2 : 0,
  workers: process.env.CI ? 1 : undefined,
  reporter: 'html',
  use: {
    baseURL: 'http://localhost:5173',
    trace: 'on-first-retry',
    screenshot: 'only-on-failure',
  },
  projects: [
    {
      name: 'chromium',
      use: { ...devices['Desktop Chrome'] },
    },
    {
      name: 'firefox',
      use: { ...devices['Desktop Firefox'] },
    },
    {
      name: 'webkit',
      use: { ...devices['Desktop Safari'] },
    },
    {
      name: 'Mobile Chrome',
      use: { ...devices['Pixel 5'] },
    },
  ],
});
```

---

## 📊 MÉTRICAS DE SUCESSO

### Meta Primária
- **100% de páginas cobertas** (35/35)
- **100% de componentes críticos cobertos** (21/21)
- **Mínimo 300 casos de teste DDT**

### Meta Secundária
- **Tempo de execução E2E < 10 minutos**
- **Taxa de sucesso de testes > 98%**
- **Cobertura de segurança > 90%**

### Métricas de Qualidade
| Métrica | Atual | Meta | Status |
|---------|-------|------|--------|
| Páginas cobertas | 52% | 100% | ⚠️ Em progresso |
| Componentes cobertos | 48% | 100% | ⚠️ Em progresso |
| Casos de teste | 284 | 300+ | ⚠️ Em progresso |
| Testes de segurança | 60% | 90% | ⚠️ Em progresso |
| Testes de performance | 0% | 100% | ❌ Crítico |

---

## 🚀 COMANDOS DE EXECUÇÃO

### Executar Todos Testes E2E
```bash
cd frontend
npx playwright test
```

### Executar por Arquivo
```bash
npx playwright test tests-e2e/auth-institutional.spec.ts
```

### Executar por Tag
```bash
npx playwright test --grep "@security"
npx playwright test --grep "@checkout"
```

### Executar com UI
```bash
npx playwright test --ui
```

### Gerar Relatório
```bash
npx playwright test --reporter=html
npx playwright show-report
```

---

## ⚠️ REGRAS E RESTRIÇÕES

### Hierarquia do Projeto (OBRIGATÓRIO)
1. **Banco de Dados** é fonte da verdade
2. **Testes Backend** definem comportamento
3. **Frontend** reflete backend
4. **Nunca** criar atalhos que contornem a API

### TDD (OBRIGATÓRIO)
1. Escrever teste PRIMEIRO
2. Executar teste → DEVE FALHAR
3. Implementar lógica
4. Executar teste → DEVE PASSAR
5. Refatorar

### Segurança
- Todo teste de erro deve garantir rollback implícito
- DDT estritamente tipado
- Asserções de estado completo (Deep Equals)
- Sanitização de todas as entradas

### Acessibilidade
- Seguir WCAG 2.1 AA
- Testar navegação por teclado
- Validar ARIA labels
- Testar com leitores de tela

---

## 📚 DOCUMENTAÇÃO DE SUPORTE

- `.agents/skills/ddt.md` - Metodologia DDT
- `docs/MAP_SPEC.md` - Especificação de testes
- `docs/MAP_FRONTEND.md` - Mapa do frontend
- `docs/HIERARQUIA_PROJETO.md` - Hierarquia
- `frontend/playwright.config.ts` - Configuração Playwright

---

## ✅ CHECKLIST FINAL

### Agente 1 - Autenticação & Institucionais
- [ ] auth-institutional.spec.ts criado
- [ ] 5 páginas institucionais testadas
- [ ] auth-authentication.spec.ts expandido
- [ ] 25+ casos de teste implementados
- [ ] Todos testes passando

### Agente 2 - Catálogo & Produtos
- [ ] catalog-complete.spec.ts criado
- [ ] product-detail.spec.ts criado
- [ ] catalog-products.spec.ts expandido
- [ ] 50+ casos de teste implementados
- [ ] Testes de performance incluídos
- [ ] Todos testes passando

### Agente 3 - Checkout & Pagamentos
- [ ] checkout-complete.spec.ts criado
- [ ] checkout-payment.spec.ts expandido
- [ ] cart-drawer.spec.ts expandido
- [ ] 40+ casos de teste implementados
- [ ] Testes de segurança críticos
- [ ] Todos testes passando

### Agente 4 - Componentes & Utilitários
- [ ] components-critical.spec.ts criado
- [ ] components-ux.spec.ts criado
- [ ] user-profile.spec.ts expandido
- [ ] 30+ casos de teste implementados
- [ ] Testes de acessibilidade
- [ ] Todos testes passando

### Validação Final
- [ ] 100% páginas cobertas
- [ ] 100% componentes cobertos
- [ ] 300+ casos de teste
- [ ] Performance < 10min
- [ ] Documentação atualizada
- [ ] Pre-commit hooks passando
- [ ] CI/CD pipeline validado

---

**Status:** 🟡 Em Planejamento  
**Última Atualização:** 2026-04-15  
**Responsável:** Arquiteto de Qualidade  
**Meta:** 100% Cobertura E2E até 2026-04-30

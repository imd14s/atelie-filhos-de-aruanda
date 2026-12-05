# 📊 MAPA DE CONTEXTO: Dashboard (React / Vite)

## 📖 1. Visão Geral
O **Dashboard** é a central de comando do Ateliê Filhos de Aruanda. Ele permite a gestão completa de produtos, pedidos, clientes, marketing, blog e configurações críticas do sistema.

### 🛠️ Tech Stack
- **Framework**: React 18 + Vite (TypeScript).
- **Estilização**: Tailwind CSS + Clsx.
- **Ícones**: Lucide React.
- **Comunicação API**: Axios (com interceptors para multitenancy).
- **Roteamento**: React Router DOM v6.

---

## 🧠 2. Arquitetura de Estado e Segurança

O Dashboard utiliza o padrão **Context API** para gerenciar estados globais e segurança.

### 🧩 Provedores Globais (`src/context/`)

| Contexto | Propósito | Principais Estados/Métodos |
|----------|-----------|---------------------------|
| **AuthContext** | Gerenciamento de sessão administrativa. | `isAuthenticated`, `login()`, `logout()`, `isLoading`. |
| **TenantContext** | Suporte a multitenancy (múltiplas lojas/instâncias). | `currentTenant`, `switchTenant()`, `X-Tenant-ID` header. |
| **ToastContext** | Notificações visuais (sucesso, erro, alerta). | `addToast()`, `removeToast()`. |
| **LoadingContext** | Bloqueio de UI durante operações pesadas. | `showLoading()`, `hideLoading()`. |

### 🛡️ Segurança e Proteção de Rotas
A segurança é garantida pelo componente `PrivateRoute` em `App.tsx`:
- Valida o token via endpoint `/health` na montagem.
- Redireciona usuários não autenticados para `/login`.
- Encapsula rotas privadas dentro do `DashboardLayout`.

---

## 🏗️ 3. Layout e Navegação

### 📐 DashboardLayout
O componente pai de todas as páginas privadas (`src/components/layout/DashboardLayout.tsx`).
- **Sidebar Dinâmica**: Navegação aninhada com suporte a categorias (Marketing, Blog, Configurações).
- **Responsividade**: Drawer lateral mobile com toggle de hambúrguer.
- **Multitenancy Sync**: Integrado ao `TenantContext` para refletir as configurações da loja selecionada.

---

## 📦 4. Módulos Funcionais (Deep Dive)

### 🛒 4.1 Catálogo & Vendas
- **Produtos (`/products`)**: Listagem com filtros avançados e gestão de variantes.
  - **Mobile**: cartões (`ProductListCard`) com miniatura de 40×40, saldos, preço e ações; carregamento incremental por botão "Carregar mais produtos".
  - **Ordenação por estoque**: aplicada no painel sobre os itens carregados (o estoque agregado do produto é fórmula no banco e não é ordenável pelo backend).
- **Pedidos (`/orders`)**: Monitoramento de vendas em tempo real e atualização de status (PENDING -> PAID -> SHIPPED).
- **Categorias (`/categories`)**: Organização hierárquica do catálogo.

### 📢 4.2 Marketing & Comunicação
- **E-mail Marketing (`/marketing/email`)**: Envio de campanhas e automações.
- **Cupons (`/marketing/coupons`)**: Gestão de descontos e validade (Padrão DDT).
- **Outdoor (`/marketing/outdoor`)**: Banners da Home com prévia, recorte (`react-easy-crop`) e ordenação. Ver `docs/spec/outdoor.md`.
- **Recuperação de Carrinho**: Automação para carrinhos abandonados.

### 📝 4.3 Blog & Conteúdo
- **Posts (`/blog/posts`)**: Editor de artigos com suporte a vídeo. (DDT: `BlogPostVideoDDT`)
- **Categorias do Blog**: Gestão de taxonomia de conteúdo.
- **Moderação**: Filtro de comentários e spam.

### ⚙️ 4.4 Configurações Críticas
- **IA (Gemini)**: Configuração de chaves e prompts para geração de descrições automáticas.
- **Integrações**: Configuração de Meios de Pagamento (Mercado Pago) e Fretes (Melhor Envio/J3Flex).
- **Audit Log**: Rastreamento de ações administrativas para segurança, ordenado do mais recente para o mais antigo, com filtros de recurso e usuário.

### 💰 4.5 Financeiro & Operação (`/financeiro`)
- **Página única com abas** (`?tab=financeiro|estoque|precificacao|insumos|canais`), sem recarregar.
- **Financeiro**: VGV de hoje/mês/7-30-90 dias, lucro estimado, despesas, resultado, comparativo com período anterior, canais, top produtos, vendas manuais e despesas.
- **Estoque**: saldo das variantes do site com ajuste rápido + itens avulsos com histórico de movimentações.
- **Precificação**: fichas técnicas com **custo de produção** (insumos, mão de obra, custos fixos, embalagem) e margem por ficha; clicar no card abre o modal com a composição, o preço base e o preço de cada canal de venda.
- **Canais de Venda**: taxas fixas da empresa (impostos, custo do site, taxa de pagamento, perda e margem padrão) + canais de venda com lista livre de taxas (`%` e `R$`).
- **Insumos**: cadastro com quantidade/preço da embalagem e custo unitário calculado.
- **Serviço**: `src/services/FinanceService.ts`; **tipos**: `src/types/finance.ts`; **spec**: `docs/spec/finance.md`; **doc do painel**: `dashboard/docs/finance.md`.

---

## 🛠️ 5. Guia de Desenvolvimento

### Criando uma Nova Página
1. Crie o diretório em `src/pages/<nome-do-modulo>/`.
2. Implemente o componente principal.
3. Se houver lógica de negócio complexa, utilize o padrão **DDT** criando uma pasta `__tests__` adjacente (camada Unit).
4. Crie ou expanda o arquivo correspondente em `tests-e2e/<nome-do-modulo>.spec.ts` (camada E2E) cobrindo: jornadas felizes, falhas de autenticação, vetores de ataque (XSS/SQLi), RBAC entre roles.
5. Registre a rota em `src/App.tsx` dentro do bloco `PrivateRoute`.
6. Adicione o item correspondente no `navItems` do `DashboardLayout.tsx`.

### 🧪 Camadas de Teste — Sempre 3
| Camada | Stack | Quando usar |
|---|---|---|
| **Unit** | Jest + Testing Library, `*.test.tsx`, `jest.mock` permitido | Lógica de componente isolada, validações de form, hooks |
| **Integration** | MSW (futuro) | Validar contrato HTTP entre serviços e backend sem subir Spring Boot |
| **E2E** | Playwright, `tests-e2e/*.spec.ts`, **sem mocks**, backend real | Jornada de usuário, segurança (XSS/SQLi/RBAC), regressão de UX |

**Regra:** testes de fluxo entre páginas/componentes vão para E2E. Não use `jest.mock(ProductService)` para simular fluxo — isso é anti-padrão e re-implementa o backend em TS, divergindo silenciosamente do real.

### Padrão DDT em Specs E2E (obrigatório)
Cada spec em `tests-e2e/` deve seguir o padrão DDT (ver `./.agents/skills/ddt.md`):

```typescript
interface ScenarioName {
  scenarioId: string;          // 'T01', 'SEC02', 'BV03'
  description: string;
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  // ... campos do cenário
  expectedResult: 'success' | 'error' | 'redirect';
  expectedErrorMessage?: string;
}

const matrix: readonly ScenarioName[] = [
  { scenarioId: 'T01', description: 'Caminho feliz', securityLevel: 'LOW', /* ... */ },
  { scenarioId: 'SEC01', description: 'XSS no campo X', securityLevel: 'CRITICAL', /* ... */ },
];

for (const scenario of matrix) {
  test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
    /* asserções */
  });
}
```

### Exemplo de Uso de Contexto
```tsx
import { useAuth } from '../../context/AuthContext';
import { useTenant } from '../../context/TenantContext';

export function MyComponent() {
  const { logout } = useAuth();
  const { currentTenant } = useTenant();
  
  return (
    <div>
      <h1>Loja: {currentTenant?.name}</h1>
      <button onClick={logout}>Sair</button>
    </div>
  );
}
```

---

*Este documento será atualizado conforme a evolução do Dashboard. Última atualização: 2026-05-01 (Padronização).*
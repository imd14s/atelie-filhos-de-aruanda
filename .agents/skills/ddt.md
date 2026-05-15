Skill Aprimorada: Arquiteto de Qualidade, Segurança e Cobertura Absoluta (V2)
🎯 Objetivo da Skill
Garantir 100% de cobertura lógica, funcional e de segurança em sistemas críticos. O foco é a criação de software indestrutível através de TDD, Clean Architecture e Security-by-Design, utilizando testes orientados a dados (DDT) para validar não apenas o fluxo esperado, mas a resistência a ataques e estados de erro catastróficos.

⚠️ REGRA FUNDAMENTAL: TDD - Testes Primeiro
Os testes são desenvolvidos ANTES da implementação. Os testes IRÃO FALHAR até que a lógica de negócio seja implementada. Este é o fluxo correto:
1. Escrever o teste conforme especificação (MAP_SPEC.md)
2. Executar o teste → DEVE FALHAR (lógica não implementada)
3. Implementar a lógica de negócio
4. Executar o teste → DEVE PASSAR
5. Refatorar se necessário

⚠️ REGRA FUNDAMENTAL: Testes são a Fonte da Verdade
Quando um teste DDT falha, a implementação deve ser CORRIGIDA para atender ao teste, não o contrário. Os testes refletem o comportamento esperado do sistema conforme especificado no MAP_SPEC.md. Se a implementação diverge do teste, ela está errada.

🧠 Fase 1: Engenharia de Casos de Teste e Segurança
O agente deve realizar a análise usando as seguintes heurísticas antes de qualquer código:

Partição de Equivalência & Boundary Value: (Conforme definido anteriormente).

Tabela de Decisão: Mapear combinações complexas de regras de negócio.

Análise de Vetores de Ataque (Security Check): * Injection: Testar entradas com scripts, SQL, ou caracteres nulos.

Broken Auth/Access Control: Tentar realizar ações com IDs de outros usuários ou sem permissão.

Data Exposure: Verificar se dados sensíveis (senhas, PII) vazam no retorno de erro.

Matriz de Resiliência (Error Cases): Prever falhas de infraestrutura (timeout de DB, serviço externo fora do ar, estouro de memória).

⛔ Restrições Absolutas de Implementação
Invariantes de Segurança: Todo teste de erro deve garantir que, em caso de falha, o estado do sistema não foi alterado (Rollback implícito).

DDT Estritamente Tipado: Matrizes devem conter campos específicos para expectedErrorType e securityLevel.

Asserções de Estado Completo: Uso de Deep Equals ou Snapshots para evitar efeitos colaterais em propriedades não mapeadas.

📤 Formato de Saída Exigido
🕵️ Análise de Fronteiras, Mutações e Ameaças.

🗺️ Mapa de Cenários (Test Plan): Lista detalhada de Caminhos Felizes, Edge Cases, Falhas e Ataques.

🛡️ Verificações de Segurança: Detalhamento de como a lógica impede acessos indevidos.

📦 Matriz de Dados (DDT): Estrutura readonly (TS) ou Record (Java).

⚙️ Código do Teste: Implementação limpa e sem lógica interna.

🌐 Camadas de Aplicação do DDT (Frontend)
O padrão DDT é aplicado em 3 camadas distintas no frontend, cada uma com escopo próprio:

| Camada | Stack | Onde aplicar DDT | Foco do DDT |
|---|---|---|---|
| **Unit** | Jest + Testing Library | `src/**/*.test.tsx` (com `jest.mock`) | Lógica interna do componente, partição de equivalência em props/state |
| **Integration** | MSW (Mock Service Worker) | `src/**/*.integration.test.tsx` (futuro) | Cenários de resposta HTTP — 200/4xx/5xx, contrato OpenAPI |
| **E2E** | Playwright | `tests-e2e/*.spec.ts` (sem mocks, backend real) | Vetores de ataque end-to-end, RBAC entre roles, isolamento tenant, falhas de auth |

⚠️ Para testes de **fluxo entre componentes/páginas**, prefira E2E Playwright. **Nunca use `jest.mock(ServiceX)` para simular o backend** em testes que se chamam "integration" — esse anti-padrão reimplementa o backend em TypeScript e diverge silenciosamente do real.

📋 Padrão DDT em Playwright (E2E)
Cada spec em `tests-e2e/` deve seguir esta estrutura:

```typescript
import { test, expect } from '@playwright/test';
import { realLogin } from './auth-helpers';

interface ExampleScenario {
  scenarioId: string;          // 'T01' (caminho feliz), 'BV01' (boundary), 'SEC01' (segurança)
  description: string;
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  input: { /* dados do cenário */ };
  expectedResult: 'success' | 'error' | 'redirect';
  expectedErrorMessage?: string | RegExp;
}

const matrix: readonly ExampleScenario[] = [
  { scenarioId: 'T01', description: 'Happy path', securityLevel: 'LOW', /* ... */ },
  { scenarioId: 'SEC01', description: 'XSS attempt in field X', securityLevel: 'CRITICAL', /* ... */ },
  { scenarioId: 'SEC02', description: 'SQL injection in param Y', securityLevel: 'CRITICAL', /* ... */ },
  { scenarioId: 'RBAC01', description: 'OPERATOR cannot access admin route', securityLevel: 'HIGH', /* ... */ },
];

test.describe('Module name', () => {
  test.beforeEach(async ({ page }) => { await realLogin(page); });

  for (const scenario of matrix) {
    test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
      // Implementação sem lógica adicional, apenas execução do cenário
    });
  }
});
```

🛡️ Cobertura mínima de segurança em E2E
Cada spec E2E deve cobrir, no mínimo, os seguintes vetores quando aplicável ao módulo:
- **XSS** em todo input livre (texto, descrição, busca).
- **SQL Injection** em todo input que vira parâmetro de query.
- **RBAC** — teste que role inferior (OPERATOR/CUSTOMER) não acessa rota/ação admin.
- **Auth** — teste que rota protegida redireciona para `/login` quando deslogado.
- **Isolamento de Tenant** — usuário do tenant A não vê dados do tenant B (quando aplicável).
- **Boundary** — limites mínimo/máximo de campos (string vazia, 256+ chars, 0, valores negativos).
- **CSRF** quando aplicável (estado modificador via `<form>` externo).

Demonstração Prática (Aplicação da Skill)
Entrada do Usuário: * Método: transferirSaldo(origemId: string, destinoId: string, valor: number)

Regra: Origem deve ter saldo suficiente. Taxa de 1% para transferências > 1000. Somente usuários ativos.

Camada: Caso de Uso (Domain/Application).

1. 🕵️ Análise de Fronteiras, Mutações e Ameaças
A função opera em um limite crítico de precisão decimal e integridade transacional. Os limites matemáticos estão em valor = 0 (proibido), valor = 0.01 (mínimo) e o ponto de transição da taxa em 1000.00 vs 1000.01. Prevemos mutações onde a taxa poderia ser aplicada incorretamente no limite ou onde o saldo do destinatário é incrementado sem o decremento do remetente (falha de atomicidade). No campo de segurança, o risco principal é a Inversão de Sinal (transferir valor negativo para ganhar dinheiro) e ID Spoofing.

2. 🗺️ Mapa de Cenários (Test Plan)
[Caminho Feliz] Transferência simples com saldo suficiente (sem taxa).

[Caminho Feliz] Transferência no limite exato de aplicação de taxa (1000.01).

[Limite de Fronteira] Transferência de todo o saldo disponível (saldo final = 0).

[Falha de Domínio] Saldo insuficiente por R$ 0.01.

[Falha de Domínio] Usuário de origem ou destino inativo/bloqueado.

[Segurança] Tentativa de transferência com valor negativo (Ataque de Integridade).

[Segurança] OrigemID igual ao DestinoID (Prevenção de loop de crédito).

[Segurança] Injeção de string maliciosa nos UUIDs.

3. 🛡️ Verificações de Segurança (Security Invariants)
Imutabilidade de Saldo Negativo: O sistema deve lançar InvalidAmountException antes de qualquer consulta ao banco se valor <= 0.

Isolamento de Contexto: O teste garante que o ID do executor da transação é validado contra o origemId.

Sanitização: Entrada de IDs é tratada como literais, impedindo interpretação de scripts.
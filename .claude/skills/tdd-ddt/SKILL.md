---
name: tdd-ddt
description: TDD e Data-Driven Testing — qualidade, segurança e cobertura absoluta com testes orientados a dados, seguindo o fluxo TDD e garantindo 100% de cobertura lógica, funcional e de segurança.
---

# Skill: Arquiteto de Qualidade, Segurança e Cobertura Absoluta (V2)

## Objetivo da Skill
Garantir 100% de cobertura lógica, funcional e de segurança em sistemas críticos. O foco é a criação de software indestrutível através de TDD, Clean Architecture e Security-by-Design, utilizando testes orientados a dados (DDT) para validar não apenas o fluxo esperado, mas a resistência a ataques e estados de erro catastróficos.

## REGRA FUNDAMENTAL: TDD - Testes Primeiro
Os testes são desenvolvidos ANTES da implementação. Os testes IRÃO FALHAR até que a lógica de negócio seja implementada. Este é o fluxo correto:
1. Escrever o teste conforme especificação (MAP_SPEC.md)
2. Executar o teste → DEVE FALHAR (lógica não implementada)
3. Implementar a lógica de negócio
4. Executar o teste → DEVE PASSAR
5. Refatorar se necessário

## REGRA FUNDAMENTAL: Testes são a Fonte da Verdade
Quando um teste DDT falha, a implementação deve ser CORRIGIDA para atender ao teste, não o contrário. Os testes refletem o comportamento esperado do sistema conforme especificado no MAP_SPEC.md. Se a implementação diverge do teste, ela está errada.

## Fase 1: Engenharia de Casos de Teste e Segurança
O agente deve realizar a análise usando as seguintes heurísticas antes de qualquer código:

- Partição de Equivalência & Boundary Value
- Tabela de Decisão: Mapear combinações complexas de regras de negócio
- Análise de Vetores de Ataque (Security Check)
- Matriz de Resiliência (Error Cases)

## Restrições Absolutas de Implementação
- Invariantes de Segurança: Todo teste de erro deve garantir que, em caso de falha, o estado do sistema não foi alterado (Rollback implícito)
- DDT Estritamente Tipado: Matrizes devem conter campos específicos para expectedErrorType e securityLevel
- Asserções de Estado Completo: Uso de Deep Equals ou Snapshots para evitar efeitos colaterais em propriedades não mapeadas

## Formato de Saída Exigido
- Análise de Fronteiras, Mutações e Ameaças
- Mapa de Cenários (Test Plan)
- Verificações de Segurança
- Matriz de Dados (DDT)
- Código do Teste

## Camadas de Aplicação do DDT (Frontend)
O padrão DDT é aplicado em 3 camadas distintas no frontend, cada uma com escopo próprio:

| Camada | Stack | Onde aplicar DDT | Foco do DDT |
|--------|-------|------------------|-------------|
| Unit | Jest + Testing Library | `src/**/*.test.tsx` (com `jest.mock`) | Lógica interna do componente, partição de equivalência em props/state |
| Integration | MSW (Mock Service Worker) | `src/**/*.integration.test.tsx` (futuro) | Cenários de resposta HTTP — 200/4xx/5xx, contrato OpenAPI |
| E2E | Playwright | `tests-e2e/*.spec.ts` (sem mocks, backend real) | Vetores de ataque end-to-end, RBAC entre roles, isolamento tenant, falhas de auth |

Para testes de **fluxo entre componentes/páginas**, prefira E2E Playwright. **Nunca use `jest.mock(ServiceX)` para simular o backend** em testes que se chamam "integration" — esse anti-padrão reimplementa o backend em TypeScript e diverge silenciosamente do real.

## Cobertura mínima de segurança em E2E
Cada spec E2E deve cobrir, no mínimo, os seguintes vetores quando aplicável ao módulo:
- **XSS** em todo input livre (texto, descrição, busca)
- **SQL Injection** em todo input que vira parâmetro de query
- **RBAC** — teste que role inferior (OPERATOR/CUSTOMER) não acessa rota/ação admin
- **Auth** — teste que rota protegida redireciona para `/login` quando deslogado
- **Isolamento de Tenant** — usuário do tenant A não vê dados do tenant B (quando aplicável)
- **Boundary** — limites mínimo/máximo de campos (string vazia, 256+ chars, 0, valores negativos)
- **CSRF** quando aplicável (estado modificador via `<form>` externo)

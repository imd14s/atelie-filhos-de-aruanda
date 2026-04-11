# Task: Roadmap para 100% de Cobertura Backend (DDT)

Este documento detalha as frentes de trabalho necessárias para atingir a cobertura total, priorizando módulos críticos de negócio e segurança.

## 📋 Checklist de Operação

- [ ] **Seção 1: Núcleo de Vendas & Checkout (URGENTE)**
    - [ ] `CheckoutService`: Cobrir 37+ branches de validação de impostos e cupons.
    - [ ] `OrderService`: Testar 89+ branches de lógica de status e orquestração.
    - [ ] `ReverseLogisticsService`: Implementar suite DDT (atualmente em 0%).
    - [ ] `CheckoutValidationService`: Validar 47 branches de integridade do carrinho.

- [ ] **Seção 2: Catálogo & Inventário (CONSOLIDAÇÃO)**
    - [ ] `ProductService`: Adicionar testes para os 100 branches legados restantes.
    - [ ] `ProductVariantService`: Implementar cobertura de branch (atualmente em 0%).
    - [ ] `InventoryService`: Validar integrações de baixa de estoque e reserva.

- [ ] **Seção 3: Marketing & Engajamento (AUTOMATIZAÇÃO)**
    - [ ] `AbandonedCartService`: Implementar testes DDT do zero (0% coverage).
    - [ ] `EmailQueueJob`: Testar estabilidade do processamento ascríncrono.
    - [ ] `EmailTemplateService`: Validar renderização de templates dinâmicos.

- [ ] **Seção 4: Infraestrutura & API (POLIMENTO)**
    - [ ] Auditoria de Mappers: Garantir 100% de cobertura nos mappers MapStruct.
    - [ ] Controllers Auxiliares: Cobrir fluxos de exceção em `AdminPaymentController`, etc.

## 📊 Metas de Cobertura
- **Módulos Críticos**: 100% Branch Coverage.
- **Módulos Auxiliares**: >90% Branch Coverage.
- **Global**: 100% Instruction Coverage.

## 🤖 Orientações Técnicas para Agentes (Contexto de Execução)

Para garantir a consistência e qualidade, siga estas diretrizes ao executar as tarefas:

### 1. Padrão DDT (Data-Driven Testing)
- **Framework**: JUnit 5 com `@ParameterizedTest`.
- **Provedores**: Utilize classes estáticas que implementam `ArgumentsProvider` para separar os dados do teste da lógica.
- **Referência Ouro**: Veja [ProductServiceDDTTest.java](file:///home/imdias/workspace/AtelieFilhosDeAruanda-/backend/src/test/java/com/atelie/ecommerce/application/service/catalog/product/ProductServiceDDTTest.java) como modelo de implementação.

### 2. Arquitetura e Isolação
- **Clean Architecture**: Mantenha a separação entre `Service` (Negócio), `Domain` (Entidades) e `Infrastructure` (Persistência/External).
- **Mocks**: Utilize Mockito (`BDDMockito` style: `given(...).willReturn(...)`) para todas as dependências do serviço.
- **Banco de Dados**: Testes de Integração de Controller devem usar o profile `test` (H2 em memória).

### 3. Segurança e Validação
- **RBAC**: Sempre valide as roles `ADMIN`, `EMPLOYEE` e `CUSTOMER` via `@WithMockUser`.
- **Hardening**: Testes de serviço devem incluir tentativas de injeção (SQLi/XSS) para validar os mecanismos de limpeza.
- **Status Codes**: Garanta que erros de validação retornem `422 Unprocessable Entity` via `GlobalExceptionHandler`.

### 4. Ciclo de Vida
1. Leia a Spec correspondente no `docs/spec/`.
2. Execute o JaCoCo para identificar o gap de branch exato.
3. Crie o teste que falha (Red).
4. Implemente a cobertura/refatoração necessária (Green).
5. Valide no terminal (`mvn test`).

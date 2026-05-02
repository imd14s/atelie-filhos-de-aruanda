# Backend Test Audit Report

## Status Atual

### Branches Criadas
- [x] `test-fix-mapper-tests` - Em andamento (UserAddressMapper corrigido)
- [ ] `test-fix-product-creation` - Pendente
- [ ] `test-implement-placeholders` - Pendente
- [ ] `test-fix-service-engine` - Pendente
- [ ] `test-fix-drivers` - Pendente
- [ ] `test-coverage-services` - Pendente
- [ ] `test-coverage-controllers` - Pendente
- [ ] `test-concurrency-resilience` - Pendente

### Resumo da Auditoria

### Estatísticas Gerais
- **Total de arquivos de teste:** 300
- **Total de testes executados:** 3,473
- **Testes com falha:** 17
- **Testes com erro:** 25
- **Cobertura atual:** ~78% (estimativa baseada no JaCoCo)
- **Meta de cobertura:** 100%

---

## 1. Testes Falhando (Crítico)

### 1.1 UserAddressMapperDDTTest (16 erros)
**Arquivo:** `src/test/java/com/atelie/ecommerce/api/customer/mapper/UserAddressMapperDDTTest.java`
- **ToDomainTests:** 7 erros - ApplicationContext failure
- **ToResponseTests:** 7 erros - ApplicationContext failure
- **IntegrationTests:** 2 erros - ApplicationContext failure
- **Causa:** Problema de configuração do Spring Context nos testes de mapper
- **Solução:** Remover `@SpringBootTest` e usar testes unitários puros com `@ExtendWith(MockitoExtension.class)`

### 1.2 MarketingMappersDDTTest (22 erros)
**Arquivo:** `src/test/java/com/atelie/ecommerce/api/marketing/mapper/MarketingMappersDDTTest.java`
- **ToEntityTests:** 6 erros
- **ToResponseTests:** 8 erros
- **ToValidationResponseTests:** 4 erros
- **RoundTripTests:** 2 erros
- **Causa:** Mesmo problema do UserAddressMapper - configuração excessiva do Spring
- **Solução:** Converter para testes unitários simples sem Spring Boot

### 1.3 ProductCreationDDTTest (3 falhas)
**Arquivo:** `src/test/java/com/atelie/ecommerce/application/service/catalog/product/ProductCreationDDTTest.java`
- **Falha [2]:** `expected: <2> but was: <1>` - Linha 111
- **Falha [3]:** `expected: <2> but was: <1>` - Linha 111
- **Falha [5]:** `NullPointerException` ao invés de `NotFoundException` - Linha 105
- **Causa:** 
  - Cenários 2 e 3: Lógica de variante não está criando quantidade esperada de itens
  - Cenário 5: ProdutoService não está lançando NotFoundException corretamente
- **Solução:** Ajustar implementação do ProductService para tratar null e lançar NotFoundException

### 1.4 MelhorEnvioAuthServiceDDTTest (3 erros)
**Arquivo:** `src/test/java/com/atelie/ecommerce/application/service/shipping/MelhorEnvioAuthServiceDDTTest.java`
- **Causa:** Provável erro de configuração ou dependência externa
- **Solução:** Mockar dependências externas adequadamente

### 1.5 AdminBootstrapDDTTest (2 falhas)
**Arquivo:** `src/test/java/com/atelie/ecommerce/infrastructure/bootstrap/AdminBootstrapDDTTest.java`
- **Falha:** "Test not implemented - placeholder for future implementation"
- **Causa:** Teste placeholder não implementado
- **Solução:** Implementar testes reais para bootstrap do admin

### 1.6 DriverRegistryDDTTest (2 falhas)
**Arquivo:** `src/test/java/com/atelie/ecommerce/infrastructure/serviceengine/DriverRegistryDDTTest.java`
- **Causa:** Registro de drivers não está funcionando conforme esperado
- **Solução:** Revisar lógica de registro e injeção de drivers

### 1.7 DriverConfigReaderDDTTest (1 falha)
**Arquivo:** `src/test/java/com/atelie/ecommerce/infrastructure/serviceengine/util/DriverConfigReaderDDTTest.java`
- **Causa:** Leitura de configuração de drivers com problema
- **Solução:** Ajustar leitura e parse de configuração

### 1.8 JpaServiceProviderConfigGatewayDDTTest (1 falha)
**Arquivo:** `src/test/java/com/atelie/ecommerce/infrastructure/service/JpaServiceProviderConfigGatewayDDTTest.java`
- **Causa:** Gateway de configuração de provedores com falha
- **Solução:** Corrigir persistência/recuperação de configurações

### 1.9 ServiceEngineConfigDDTTest (1 falha)
**Arquivo:** `src/test/java/com/atelie/ecommerce/infrastructure/service/ServiceEngineConfigDDTTest.java`
- **Causa:** Configuração da ServiceEngine incompleta
- **Solução:** Implementar configuração completa

### 1.10 J3FlexDriverDDTTest (1 falha)
**Arquivo:** `src/test/java/com/atelie/ecommerce/infrastructure/service/shipping/J3FlexDriverDDTTest.java`
- **Causa:** Driver de shipping J3Flex com comportamento inesperado
- **Solução:** Revisar implementação do driver

### 1.11 GenericWebhookDriverDDTTest (2 falhas)
**Arquivo:** `src/test/java/com/atelie/ecommerce/infrastructure/service/webhook/GenericWebhookDriverDDTTest.java`
- **Causa:** Webhook genérico não está processando corretamente
- **Solução:** Ajustar lógica de processamento de webhooks

### 1.12 UniversalWebhookDriverDDTTest (1 falha)
**Arquivo:** `src/test/java/com/atelie/ecommerce/infrastructure/service/webhook/UniversalWebhookDriverDDTTest.java`
- **Causa:** Similar ao GenericWebhookDriver
- **Solução:** Padronizar processamento de webhooks

---

## 2. Gaps de Cobertura (Para 100%)

### 2.1 Serviços de Domínio
- [ ] **AffiliateService** - Casos de cancelamento e estorno
- [ ] **SubscriptionService** - Renovação automática e retry
- [ ] **OrderService** - Fluxos de reembolso parcial
- [ ] **PaymentService** - Reconciliação de pagamentos

### 2.2 Controllers API
- [ ] **BlogController** - Testes de integração completos
- [ ] **AnalyticsController** - Métricas avançadas
- [ ] **SubscriptionController** - Gerenciamento de assinaturas
- [ ] **WebhookController** - Todos os provedores

### 2.3 Repositórios
- [ ] **UserRepository** - Consultas customizadas
- [ ] **OrderRepository** - Filtros complexos
- [ ] **ProductRepository** - Buscas full-text
- [ ] **SubscriptionRepository** - Consultas de recorrência

### 2.4 Utilitários
- [ ] **DateUtil** - Timezones e fusos
- [ ] **MoneyUtil** - Arredondamentos
- [ ] **Validator** - Validações de domínio
- [ ] **SecurityUtils** - Métodos de criptografia

### 2.5 Casos de Borda
- [ ] **Concurrency** - Race conditions em estoque
- [ ] **Timeout** - Serviços externos lentos
- [ ] **Rollback** - Transações distribuídas
- [ ] **Integration Failure** - Queda de serviços dependentes

---

## 3. Tarefas para Múltiplos Agentes

### Task 1: Corrigir Testes de Mapper (Priority: HIGH)
**Branch:** `test-fix-mapper-tests`
- [ ] UserAddressMapperDDTTest - Converter para teste unitário puro
- [ ] MarketingMappersDDTTest - Converter para teste unitário puro
- [ ] Remover `@SpringBootTest` de testes de mapeamento
- [ ] Adicionar mocks do MapStruct se necessário
- [ ] Validar 100% de cobertura dos mappers

### Task 2: Corrigir ProductCreationDDTTest (Priority: HIGH)
**Branch:** `test-fix-product-creation`
- [ ] Ajustar cenário [2] - Validação de quantidade de variantes
- [ ] Ajustar cenário [3] - Validação de quantidade de variantes
- [ ] Corrigir cenário [5] - Lançar NotFoundException ao invés de NPE
- [ ] Validar que ProductService.saveProduct trata null corretamente
- [ ] Adicionar casos de cobertura para cenários de erro

### Task 3: Implementar Testes Placeholder (Priority: MEDIUM)
**Branch:** `test-implement-placeholders`
- [ ] AdminBootstrapDDTTest - Implementar testes reais
- [ ] Remover `Assertions.fail()` e substituir por testes funcionais
- [ ] Testar criação de admin padrão
- [ ] Testar bootstrap de configurações iniciais

### Task 4: Service Engine Tests (Priority: MEDIUM)
**Branch:** `test-fix-service-engine`
- [ ] DriverRegistryDDTTest - Corrigir falhas
- [ ] DriverConfigReaderDDTTest - Ajustar leitura de config
- [ ] ServiceEngineConfigDDTTest - Implementar configuração completa
- [ ] JpaServiceProviderConfigGatewayDDTTest - Corrigir gateway

### Task 5: Shipping & Webhook Drivers (Priority: MEDIUM)
**Branch:** `test-fix-drivers`
- [ ] MelhorEnvioAuthServiceDDTTest - Mockar dependências externas
- [ ] J3FlexDriverDDTTest - Corrigir driver de shipping
- [ ] GenericWebhookDriverDDTTest - Ajustar processamento
- [ ] UniversalWebhookDriverDDTTest - Padronizar webhooks

### Task 6: Aumentar Cobertura - Serviços (Priority: LOW)
**Branch:** `test-coverage-services`
- [ ] AffiliateService - Casos de comissão e estorno
- [ ] SubscriptionService - Renovação e retry
- [ ] OrderService - Reembolso e cancelamento
- [ ] PaymentService - Reconciliação

### Task 7: Aumentar Cobertura - Controllers (Priority: LOW)
**Branch:** `test-coverage-controllers`
- [ ] BlogController - Testes completos
- [ ] AnalyticsController - Métricas
- [ ] SubscriptionController - Gerenciamento
- [ ] WebhookController - Provedores

### Task 8: Testes de Concorrência e Resiliência (Priority: LOW)
**Branch:** `test-concurrency-resilience`
- [ ] InventoryConcurrencyDDTTest - Expandir cenários
- [ ] Race conditions em estoque
- [ ] Timeouts de serviços externos
- [ ] Rollback de transações

---

## 4. Padrões de Implementação

### Regras para TODOS os Agentes:
1. **Seguir DDT (Data-Driven Testing)** conforme `@.agents/skills/ddt.md`
2. **TDD - Testes Primeiro:** Escrever testes antes da implementação
3. **Branch por tarefa:** Criar branch a partir da `dev` com nome descritivo
4. **Validação:** Rodar testes individualmente e depois `./scripts/backend.sh`
5. **Cobertura:** Garantir 100% de cobertura nos arquivos modificados
6. **Revisão:** Solicitar permissão antes de merge com `dev`
7. **Padrões:** Seguir convenções do projeto (camelCase, nomes descritivos, etc.)

### Estrutura de Testes DDT:
```java
@DDT
class ServiceDDTTest {
    // 1. Matriz de dados DDT
    private static final Stream<Arguments> DDT_MATRIX = Stream.of(
        // Cenários felizes, borda, falha e segurança
    );

    // 2. Teste parametrizado
    @ParameterizedTest
    @MethodSource("DDT_MATRIX")
    void scenarioName(ScenarioData data) {
        // 3. Execução e validação
    }
}
```

### Matriz de Casos de Teste:
- **Happy Path:** Fluxo normal esperado
- **Boundary:** Limites e valores extremos
- **Error:** Validações e exceções de domínio
- **Security:** Injeção, autenticação, acesso
- **Edge Case:** Null, vazio, duplicado

---

## 5. Métricas de Sucesso

- [ ] 0 falhas nos testes
- [ ] 0 erros nos testes
- [ ] 100% de cobertura nas classes modificadas
- [ ] Todos os testes passando no script `backend.sh`
- [ ] Code review aprovado
- [ ] Branch merged em `dev`
- [ ] Branch de feature deletada após merge

---

## 6. Próximos Passos

1. **Imediato:** Task 1 e Task 2 (testes falhando críticos)
2. **Curto Prazo:** Task 3, 4 e 5 (demais falhas)
3. **Longo Prazo:** Task 6, 7 e 8 (cobertura 100%)
4. **Contínuo:** Manter cobertura em novas funcionalidades

---

**Data da Auditoria:** 2026-05-02
**Responsável:** Agente de Qualidade
**Status:** Em andamento

---

## 7. Instruções para Agentes

### Agente 1: Correção de Testes de Mapper
**Branch:** `test-fix-mapper-tests`
**Arquivos:**
- `src/test/java/com/atelie/ecommerce/api/customer/mapper/UserAddressMapperDDTTest.java` (CONCLUÍDO)
- `src/test/java/com/atelie/ecommerce/api/marketing/mapper/MarketingMappersDDTTest.java` (PENDENTE)

**Comandos:**
```bash
cd /home/imdias/workspace/AtelieFilhosDeAruanda-
git checkout test-fix-mapper-tests
./mvnw test -Dtest=UserAddressMapperDDTTest -q
./mvnw test -Dtest=MarketingMappersDDTTest -q
./scripts/backend.sh
```

**Critério de Sucesso:**
- [ ] UserAddressMapperDDTTest: 17 testes passando
- [ ] MarketingMappersDDTTest: 22 testes passando
- [ ] 0 falhas
- [ ] 0 erros
- [ ] 100% cobertura

---

### Agente 2: ProductCreationDDTTest
**Branch:** `test-fix-product-creation`
**Arquivo:** `src/test/java/com/atelie/ecommerce/application/service/catalog/product/ProductCreationDDTTest.java`

**Problemas:**
1. Linha 111: `expected: <2> but was: <1>` - Cenários 2 e 3
2. Linha 105: NPE ao invés de NotFoundException - Cenário 5

**Comandos:**
```bash
cd /home/imdias/workspace/AtelieFilhosDeAruanda-
git checkout test-fix-product-creation
./mvnw test -Dtest=ProductCreationDDTTest -q
./scripts/backend.sh
```

**Critério de Sucesso:**
- [ ] 5 testes passando
- [ ] 0 falhas
- [ ] 0 erros

---

### Agente 3: Testes Placeholder
**Branch:** `test-implement-placeholders`
**Arquivo:** `src/test/java/com/atelie/ecommerce/infrastructure/bootstrap/AdminBootstrapDDTTest.java`

**Tarefa:**
- Substituir `Assertions.fail()` por testes reais
- Testar criação de admin padrão
- Testar bootstrap de configurações

**Comandos:**
```bash
cd /home/imdias/workspace/AtelieFilhosDeAruanda-
git checkout test-implement-placeholders
./mvnw test -Dtest=AdminBootstrapDDTTest -q
./scripts/backend.sh
```

---

### Agente 4: Service Engine
**Branch:** `test-fix-service-engine`
**Arquivos:**
- `DriverRegistryDDTTest.java`
- `DriverConfigReaderDDTTest.java`
- `ServiceEngineConfigDDTTest.java`
- `JpaServiceProviderConfigGatewayDDTTest.java`

**Comandos:**
```bash
cd /home/imdias/workspace/AtelieFilhosDeAruanda-
git checkout test-fix-service-engine
./mvnw test -Dtest=DriverRegistryDDTTest -q
./mvnw test -Dtest=DriverConfigReaderDDTTest -q
./mvnw test -Dtest=ServiceEngineConfigDDTTest -q
./mvnw test -Dtest=JpaServiceProviderConfigGatewayDDTTest -q
./scripts/backend.sh
```

---

### Agente 5: Drivers (Shipping/Webhook)
**Branch:** `test-fix-drivers`
**Arquivos:**
- `MelhorEnvioAuthServiceDDTTest.java`
- `J3FlexDriverDDTTest.java`
- `GenericWebhookDriverDDTTest.java`
- `UniversalWebhookDriverDDTTest.java`

**Comandos:**
```bash
cd /home/imdias/workspace/AtelieFilhosDeAruanda-
git checkout test-fix-drivers
./mvnw test -Dtest=MelhorEnvioAuthServiceDDTTest -q
./mvnw test -Dtest=J3FlexDriverDDTTest -q
./mvnw test -Dtest=GenericWebhookDriverDDTTest -q
./mvnw test -Dtest=UniversalWebhookDriverDDTTest -q
./scripts/backend.sh
```

---

## Workflow Padrão para Todos Agentes

1. **Criar branch a partir da dev:**
```bash
git checkout dev
git pull origin dev
git checkout -b nome-da-tarefa
```

2. **Implementar correção/teste**

3. **Validar testes individualmente:**
```bash
./mvnw test -Dtest=NomeDoTeste -q
```

4. **Validar script backend:**
```bash
./scripts/backend.sh
```

5. **Commitar mudanças:**
```bash
git add .
git commit -m "fix: descrição da correção"
```

6. **Aguardar autorização para merge**

7. **Após merge, deletar branch:**
```bash
git checkout dev
git branch -d nome-da-tarefa
```

---

## Regras DDT (Data-Driven Testing)

Seguir estritamente o padrão em `@.agents/skills/ddt.md`:

1. **Matriz de Dados:** Criar `Stream<Arguments>` com cenários
2. **Testes Parametrizados:** Usar `@ParameterizedTest` e `@MethodSource`
3. **Cenários:**
   - Happy Path (caminho feliz)
   - Boundary (limites)
   - Error (erros de domínio)
   - Security (segurança)
   - Edge Case (casos extremos)

4. **Nomenclatura:**
   - `T01`, `T02`, etc. para identificação
   - `[CF]` = Caminho Feliz
   - `[BC]` = Borda/Caso
   - `[ER]` = Erro
   - `[SG]` = Segurança

5. **Assertivas:**
   - Usar `Assertions` do JUnit 5
   - Mensagens claras e objetivas
   - Validar estado completo

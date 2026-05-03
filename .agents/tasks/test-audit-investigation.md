# 🕵️ Auditoria de Testes do Backend - Investigação e Correção

## Contexto
Foi realizada uma auditoria inicial nos testes do backend e foram identificadas diversas não conformidades com o padrão do projeto definido em `.agents/workflows/pre.md`.

## Testes Identificados com Problemas

### 1. Arquivos de Debug/Suporte em Pasta de Testes (Prioridade: ALTA)
- [ ] `backend/src/test/java/com/atelie/ecommerce/infrastructure/storage/TestContainersDebug.java`
  - **Problema**: Classe com `main()`, não é teste
  - **Ação**: Mover para `/tools` ou remover

- [ ] `backend/src/test/java/com/atelie/ecommerce/infrastructure/service/ShippingConfigDebugIT.java`
  - **Problema**: Usando `@ActiveProfiles("dev")` - ERRO GRAVE
  - **Ação**: Corrigir para `@ActiveProfiles("test")` ou mover

- [ ] `backend/src/test/java/com/atelie/ecommerce/infrastructure/persistence/JsonbReproductionTest.java`
  - **Problema**: Parece ser debug, não teste formal
  - **Ação**: Avaliar se é teste ou debug

### 2. Testes com Nomenclatura Fora do Padrão (Prioridade: MÉDIA)
- [ ] `backend/src/test/java/com/atelie/ecommerce/api/auth/AuthControllerValidateCodeTest.java`
  - **Problema**: Usa métodos `void test*` (lowercase)
  - **Padrão esperado**: `should*When*Then*` ou DDT

- [ ] `backend/src/test/java/com/atelie/ecommerce/application/service/shipping/J3FlexCepServiceTest.java`
  - **Problema**: Usa `shouldNormalizeCepCorrectly` (diferente do padrão DDT)
  - **Ação**: Avaliar padronização

### 3. Testes Desabilitados (Prioridade: ALTA)
- [ ] `backend/src/test/java/com/atelie/ecommerce/application/service/payment/MercadoPagoCustomerClientTest.java`
  - **Problema**: 3 métodos com `@Disabled`
  - **Motivo**: "RestClient mocking not working correctly"
  - **Ação**: Revisar e corrigir ou remover

- [ ] `backend/src/test/java/com/atelie/ecommerce/api/blog/BlogControllerIntegrationTest.java`
  - **Problema**: Classe inteira `@Disabled`
  - **Motivo**: "Aguardando refatoração do domínio do Blog"
  - **Ação**: Verificar status da refatoração

### 4. Arquivos de Suporte (Não são testes) (Prioridade: BAIXA)
- [ ] `backend/src/test/java/com/atelie/ecommerce/domain/model/RuleMatcherScenarioArguments.java`
  - **Tipo**: `ArgumentsProvider` (suporte para testes)
  - **Ação**: Apenas verificar se está bem documentado

- [ ] `backend/src/test/java/com/atelie/ecommerce/application/service/marketing/TestContent.java`
  - **Tipo**: Classe de suporte com `main()`
  - **Ação**: Avaliar se deve permanecer

### 5. Possíveis Duplicações (Prioridade: MÉDIA)
- [ ] `AuthServiceTest.java` vs `AuthServiceCoverageTest.java` vs `AuthServiceDDTTest.java`
  - **Ação**: Consolidar em um único arquivo

- [ ] `ProductServiceTest.java` vs `ProductServiceDDTTest.java`
  - **Ação**: Consolidar em um único arquivo

## Regras de Implementação (pre.md)

### Workflow de Implementação e Correções
1. **Criar worktree** a partir da branch `dev`
   - Nome: `task/test-audit-investigation`
   - Diretório: `../task-test-audit-investigation`

2. **Investigar CADA arquivo** listado:
   - Ler o conteúdo completo
   - Identificar violações do padrão pre.md
   - Verificar se é teste ou código de suporte
   - Documentar achados

3. **Relatar ao usuário** ANTES de qualquer modificação:
   - Listar arquivos problemáticos
   - Explicar violações encontradas
   - Propor correções
   - **Aguardar autorização explícita**

4. **NUNCA modificar testes** sem autorização (pre.md linha 37)

5. **Validar** com `./scripts/backend.sh` após correções autorizadas

6. **Após merge**: Remover worktree e branch

## Critérios de Aceite
- [ ] Todos os 306 arquivos de teste investigados
- [ ] Relatório detalhado de cada violação
- [ ] Plano de correção aprovado pelo usuário
- [ ] Correções implementadas em worktree isolado
- [ ] Validação com script backend.sh
- [ ] Worktree e branch removidos após merge

## Notas Importantes
- **Nunca modificar testes** sem autorização explícita (pre.md linha 37)
- **Sempre trabalhar em worktree** isolado (pre.md linha 13-15)
- **Branch deve ser derivada de `dev`** (pre.md linha 13)
- **Documentar tudo** em `./docs/MEMORIA.md` (pre.md linha 29-30)

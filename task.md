# Checklist de Estabilização de Testes - Backend

## 🤖 Agente 1: Admin & Security Hardening
- [ ] **AdminCacheControllerTest**
    - [ ] Corrigir status de acesso não autenticado (401 vs 403)
    - [ ] Investigar falha de interação com `ApplicationEventPublisher` mockado
- [ ] **AuditControllerTest**
    - [ ] Corrigir serialização de `Page` (UnsupportedOperationException)
    - [ ] Garantir segurança RBAC (Access Denied)
- [ ] **AdminProviderControllerTest**
    - [ ] Corrigir `UnfinishedStubbingException` no Mockito
    - [ ] Padronizar retorno de erros 404 vs 500
- [ ] **AdminRuleControllerTest**
    - [ ] Resolver falha de assertiva em mensagens de validação (UTF-8/MessageSource)

## 🤖 Agente 2: Catalog & Inventory Integrity
- [ ] **ProductVariantDDTTest**
    - [ ] Resolver `NullPointerException` em acessos a ID de entidade
    - [ ] Corrigir acesso indevido por ROLE_CUSTOMER em rotas admin
- [ ] **ProductInventoryDDTTest**
    - [ ] Corrigir injeção de `variantRepository` (está vindo null)
    - [ ] Ajustar mocks de consulta de estoque
- [ ] **ProductServiceCoverageTest**
    - [ ] Completar stubbing de métodos de serviço para evitar falhas de execução parcial
- [ ] **ProductImageControllerTest**
    - [ ] Corrigir mock de multipart-file e persistência temporária

## 🤖 Agente 3: Config, CRM & Validation Standard
- [ ] **AdminConfigControllerTest**
    - [ ] Corrigir chave JSON `configKey` vs `key` no payload
    - [ ] Padronizar status de erro de validação (400 vs 422)
- [ ] **ContactControllerDDTTest**
    - [ ] Resolver falha de assertiva em status esperado 400 (atual 422)
    - [ ] Corrigir mock de `EmailService`
- [ ] **DashboardMessageControllerTest**
    - [ ] Corrigir serialização de `Page` em buscas paginadas
- [ ] **GtinGeneratorServiceTest**
    - [ ] Corrigir lógica de cálculo do dígito verificador (Remainder 10)

## 🤖 Agente 4: Checkout, Webhooks & Infrastructure
- [ ] **MercadoPagoSubscriptionWebhookControllerDDTTest**
    - [ ] Isolar contexto de teste para evitar `ApplicationContext` failure
    - [ ] Resolver falha de mapeamento de JSON do webhook
- [ ] **CustomUserDetailsServiceTest / GoogleAuthServiceTest**
    - [ ] Garantir que exceções específicas sejam lançadas para usuários inativos/bloqueados
- [ ] **Parameterized Tests Check**
    - [ ] Localizar e fixar `@ParameterizedTest` sem `@MethodSource` ou `@ValueSource`
- [ ] **Final Build Guard**
    - [ ] Rodar `mvn clean compile test` global
    - [ ] Validar `pre-push.sh`

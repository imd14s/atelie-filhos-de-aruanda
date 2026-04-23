# 🛡️ Operação: Blindagem Total do Ateliê Filhos de Aruanda

## 🚀 Checkpoints de Estabilização

### 🛡️ Agente 01: Infraestrutura de Testes (Core)
- [x] Corrigir `ParameterResolution` em `AuthSecurityDDTTest` (converter `Arguments.of` para Record)
- [x] Ajustar rigor do Mockito em `InventoryConcurrencyDDTTest` (aplicar `lenient()`)
- [x] Validar estabilidade da suíte `MercadoPagoSecurityServiceDDTTest`

#### 🔧 Implementações Pendentes (Testes @Disabled)

**1. Brute Force Protection (AuthSecurityDDTTest)**
- [x] Implementar `validateLoginAttempts()` no AuthService - verifica bloqueio
- [x] Implementar `recordFailedLogin()` - incrementa tentativas e bloqueia após 10 falhas
- [x] Adicionar verificação de tentativas máximas (10 tentativas = bloqueio de 15 minutos)
- [x] Lançar `BusinessException` com mensagem "Too many login attempts"
- [ ] Teste `bruteForceProtection_DDT` - Implementação concluída, teste requer refactor para usar Spring mocks (@MockBean)

**2. Credential Stuffing Protection (AuthSecurityDDTTest)**
- [ ] Integrar com API de senhas vazadas (HaveIBeenPwned ou similar)
- [ ] Implementar validação de força de senha durante login
- [ ] Adicionar warning no log de segurança quando senha comprometida for detectada
- [ ] Implementar política de obrigatoriedade de troca de senha
- [ ] Testes a serem reativados: `credentialStuffingProtection_DDT` (6 cenários)

**3. Race Condition - Inventory Concurrency (InventoryConcurrencyDDTTest)** ✅
- [x] Implementar `decrementStockWithValidation()` com lock pessimista para operações de estoque no InventoryGateway
- [x] Adicionar transação com isolamento `SERIALIZABLE` para movimentações de saída
- [x] Implementar validação atômica: SELECT com `FOR UPDATE` + INSERT movimento apenas se estoque suficiente
- [x] Adicionar retry com backoff exponencial em caso de deadlock (50ms → 100ms → 200ms)
- [x] Implementar `InsufficientStockException` e `ConcurrentInventoryAccessException`
- [x] Testes reativados: `raceCondition_MultipleConcurrentDecrement`, `raceCondition_StockMustNotGoNegative` (6 testes passando)

### 📝 Agente 02: Blog e Conteúdo
- [ ] Injetar `userRepository` e `blogMapper` faltantes em `BlogCommentModerationDDTTest`
- [ ] Corrigir mapeamento de categorias em `BlogPostDDTTest` para evitar `NotFoundException`
- [ ] Sanear `JpaBlogRepositoryDDTTest` (resolver NullPointerExceptions residuais)

### 🔐 Agente 03: Segurança e Qualidade
- [x] Validar proteção anti-replay e nomenclatura no `MercadoPagoSecurityService`
- [ ] Revisar logs de erro para identificar falhas flutuantes (flakiness)
- [ ] Executar `./pre-push.sh` final e garantir 100% PASS

### 🎨 Agente 04: Frontend & Finalização
- [ ] Auditoria ESLint dashboard-admin (800 problemas detectados)
- [ ] Configurar exceções `id-length` no `eslint.config.js` (id, url, key, ref, etc)
- [ ] Eliminar uso de `any` em arquivos críticos (ProductService, Dashboard, etc)
- [ ] Rodar `npm run lint` no frontend e garantir zero erros/warnings
- [ ] Verificar integridade do build de produção (`npm run build`)
- [ ] Atualizar `./docs/spec/` com as regras de segurança implementadas (Anti-Replay)

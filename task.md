# 🏗️ TASK.md - Plano de Cobertura de Testes DDT (V1)

## 📊 Visão Geral

**Objetivo**: Criar cobertura de testes 100% para os domínios críticos do backend, seguindo metodologia DDT (Data-Driven Testing).

**Meta**: Garantir que cada feature tenha testes que validem:
- ✅ Caminho Feliz (Happy Path)
- ✅ Validação de Entrada (Field Errors)
- ✅ Edge Cases e Boundary Values
- ✅ Segurança (XSS, SQL Injection, Access Control)
- ✅ Resiliência (Falhas de infraestrutura)

---

## 🎯 Domínios e Cobertura Atual

| # | Domínio | Prioridade | Status Atual | Cobertura Alvo |
|---|---------|------------|--------------|----------------|
| 1 | **Criação de Produtos e Variantes** | 🔴 ALTA | Parcial | 100% |
| 2 | **Envio de Email (Triggers)** | 🔴 ALTA | Parcial | 100% |
| 3 | **Assinatura (Persistência)** | 🔴 ALTA | Parcial | 100% |
| 4 | **Cupons** | 🟡 MÉDIA | Parcial | 100% |
| 5 | **Assinaturas (Plans)** | 🟡 MÉDIA | Parcial | 100% |
| 6 | **Frete e Configuração** | 🟡 MÉDIA | Parcial | 100% |
| 7 | **Pagamento e Configuração** | 🟡 MÉDIA | Parcial | 100% |
| 8 | **Alerta de Estoque** | 🟢 BAIXA | Mínimo | 100% |
| 9 | **Blog** | 🟢 BAIXA | Parcial | 100% |

---

## 🧠 Metodologia DDT Aplicada

### Fase 1: Análise de Fronteiras e Mutações
Para cada domínio, analisar:
- **Boundary Values**: Limites numéricos, strings vazias vs nulas
- **Mutations**: Como o estado pode ser corrompido
- **Security Vectors**: XSS, SQL Injection, ID Spoofing

### Fase 2: Mapa de Cenários (Test Plan)
Cada domínio terá:
- `[CF]` Caminhos Felizes
- `[FE]` Field Errors (validação de entrada)
- `[BC]` Boundary Cases
- `[SI]` Security - Injeção
- `[SA]` Security - Access Control
- `[ER]` Error/Resiliência

### Fase 3: Matriz de Dados (DDT)
Testes parametrizados com matrizes tipadas:
- `scenarioName`: Identificação do caso
- `input`: Dados de entrada
- `expectedOutput`: Resultado esperado
- `expectedErrorType`: Tipo de erro (se aplicável)
- `securityLevel`: Nível de segurança

---

## 📋 TAREFAS POR AGENTE

### 📂 AGENTE 1: Criação de Produtos e Variantes
**Responsável**: Testar endpoints de produtos

#### Endpoints a testar:
- `POST /api/products` - Criar produto
- `POST /api/products/{productId}/variants` - Criar variante
- `PUT /api/products/{id}` - Atualizar produto

#### Casos de teste:
| Código | Tipo | Descrição |
|--------|------|-----------|
| PROD_CF_01 | CF | Criar produto com dados válidos |
| PROD_CF_02 | CF | Criar variante associada ao produto |
| PROD_FE_01 | FE | Produto sem nome retorna 422 |
| PROD_FE_02 | FE | Produto com preço negativo retorna 422 |
| PROD_BC_01 | BC | Preço zero deve ser aceito ou rejeitado? |
| PROD_SI_01 | SI | XSS no nome do produto retorna 422 |
| PROD_SI_02 | SI | SQL Injection na descrição retorna 422 |

#### Existing Tests:
- `ProductControllerTest.java` - Parcial
- `ProductControllerIntegrationTest.java` - Parcial

#### New Tests Needed:
- `ProductCreationDDTTest.java`
- `ProductVariantDDTTest.java`

---

### 📂 AGENTE 2: Envio de Email (Triggers)
**Responsável**: Testar configuração e triggers de email

#### Endpoints a testar:
- `GET /api/marketing/config` - Configuração atual
- `POST /api/marketing/config` - Atualizar configuração
- `GET /api/marketing/campaigns` - Listar campanhas
- `POST /api/marketing/campaigns` - Criar campanha
- `POST /api/marketing/emails/send` - Enviar email manual

#### Triggers de Email a validar:
1. **Boas-vindas**: Envio após registro
2. **Carrinho Abandonado**: Trigger após X minutos
3. **Confirmação de Pedido**: Após checkout
4. **Atualização de Status**: Shipping/Entrega
5. **Price Drop**: Quando preçoabaixa

#### Casos de teste:
| Código | Tipo | Descrição |
|--------|------|-----------|
| EMAIL_CF_01 | CF | Configurar email com dados válidos |
| EMAIL_CF_02 | CF | Criar campanha agendada |
| EMAIL_TRIGGER_01 | ER | Simular trigger de carrinho abandonado |
| EMAIL_TRIGGER_02 | ER | Simular trigger de price drop |
| EMAIL_SI_01 | SI | XSS no template de email |

#### Existing Tests:
- `EmailCampaignControllerIntegrationTest.java`
- `EmailCampaignDDTTest.java`

#### New Tests Needed:
- `EmailTriggerDDTTest.java`
- `EmailConfigDDTTest.java`

---

### 📂 AGENTE 3: Assinatura (Persistência)
**Responsável**: Testar ciclo de vida de assinaturas

#### Endpoints a testar:
- `POST /api/subscriptions` - Criar assinatura
- `GET /api/subscriptions/{id}` - Consultar assinatura
- `PUT /api/subscriptions/{id}/cancel` - Cancelar assinatura
- `POST /api/subscriptions/{id}/renew` - Renovar assinatura

#### Persistência a validar:
- Assinatura criada no banco
- Status persistido corretamente
- Datas de início/fim salvas
- Histórico de alterações

#### Casos de teste:
| Código | Tipo | Descrição |
|--------|------|-----------|
| SUB_CF_01 | CF | Criar assinatura com dados válidos |
| SUB_CF_02 | CF | Assinatura persistida no banco |
| SUB_FE_01 | FE | Assinatura sem plano retorna 422 |
| SUB_FE_02 | FE | Data inicio > data fim retorna 422 |
| SUB_BC_01 | BC | Assinatura com duração mínima (1 dia) |
| SUB_BC_02 | BC | Assinatura com duração máxima (1 ano) |

#### Existing Tests:
- `SubscriptionPlanIntegrationTest.java`

#### New Tests Needed:
- `SubscriptionPersistenceDDTTest.java`
- `SubscriptionLifecycleDDTTest.java`

---

### 📂 AGENTE 4: Cupons
**Responsável**: Testar criação e validação de cupons

#### Endpoints a testar:
- `GET /api/catalog/coupons/{code}` - Validar cupom
- `POST /api/catalog/coupons/validate` - Validar cupom (JSON)
- `POST /api/admin/marketing/coupons` - Criar cupom (Admin)
- `PUT /api/admin/marketing/coupons/{id}` - Atualizar cupom (Admin)

#### Casos de teste:
| Código | Tipo | Descrição |
|--------|------|-----------|
| COUP_CF_01 | CF | Criar cupom com discount válido |
| COUP_CF_02 | CF | Validar cupom válido retorna 200 |
| COUP_FE_01 | FE | Cupom com discount > 100% retorna erro |
| COUP_FE_02 | FE | Data de expiração no passado retorna erro |
| COUP_BC_01 | BC | Cupom com uso máximo (limite) |
| COUP_BC_02 | BC | Cupom aplicado em valor mínimo de compra |
| COUP_SA_01 | SA | Usuário tenta criar cupom sem role ADMIN |

#### Existing Tests:
- `CouponDDTTest.java`
- `AdminCouponControllerIntegrationTest.java`

---

### 📂 AGENTE 5: Assinaturas (Plans)
**Responsável**: Testar planos de assinatura

#### Endpoints a testar:
- `GET /api/subscription-plans` - Listar planos
- `POST /api/subscription-plans` - Criar plano (Admin)
- `GET /api/subscription-plans/{id}` - Detalhes do plano
- `PUT /api/subscription-plans/{id}` - Atualizar plano (Admin)

#### Casos de teste:
| Código | Tipo | Descrição |
|--------|------|-----------|
| PLAN_CF_01 | CF | Criar plano com frequência válida |
| PLAN_CF_02 | CF | Listar planos ativos |
| PLAN_FE_01 | FE | Preço negativo retorna 422 |
| PLAN_FE_02 | FE | Frequência inválida retorna 422 |
| PLAN_BC_01 | BC | Plano com conteúdo mínimo |
| PLAN_BC_02 | BC | Plano com todos os tipos de conteúdo |

#### Existing Tests:
- `SubscriptionPlanMapperDDTTest.java`

#### New Tests Needed:
- `SubscriptionPlanDDTTest.java`

---

### 📂 AGENTE 6: Frete e Configuração
**Responsável**: Testar cálculo de frete e configuração

#### Endpoints a testar:
- `POST /api/shipping/quote` - Calcular frete
- `GET /api/shipping/providers` - Listar provedores
- `POST /api/shipping/config` - Configurar运费 (Admin)

#### Casos de teste:
| Código | Tipo | Descrição |
|--------|------|-----------|
| SHIP_CF_01 | CF | Calcular frete com dados válidos |
| SHIP_CF_02 | CF | Frete com múltiplas opções |
| SHIP_FE_01 | FE | CEP inválido retorna erro |
| SHIP_FE_02 | FE | Peso negativo retorna erro |
| SHIP_BC_01 | BC | Frete para peso mínimo (0.1kg) |
| SHIP_BC_02 | BC | Frete para peso máximo (30kg) |
| SHIP_ER_01 | ER | Timeout do serviço de frete |

#### Existing Tests:
- `ShippingDDTTest.java`
- `ShippingArchitectureDDTTest.java`

---

### 📂 AGENTE 7: Pagamento e Configuração
**Responsável**: Testar configuração de pagamento

#### Endpoints a testar:
- `GET /api/settings/payments` - Listar configurações
- `POST /api/settings/payments` - Criar configuração (Admin)
- `PUT /api/settings/payments/{id}` - Atualizar configuração (Admin)
- `POST /api/checkout` - Processar pagamento

#### Casos de teste:
| Código | Tipo | Descrição |
|--------|------|-----------|
| PAY_CF_01 | CF | Processar checkout PIX válido |
| PAY_CF_02 | CF | Processar checkout cartão válido |
| PAY_CF_03 | CF | Configurar provedor de pagamento |
| PAY_FE_01 | FE | Método de pagamento inválido |
| PAY_FE_02 | FE | Parcelas inválidas (0 ou > 12) |
| PAY_SA_01 | SA | Usuário não autenticado não pode pagar |
| PAY_ER_01 | ER | Falha no gateway retorna erro adequado |

#### Existing Tests:
- `CheckoutControllerTest.java`
- `CheckoutControllerIntegrationTest.java`
- `PaymentSettingsControllerTest.java`

#### New Tests Needed:
- `PaymentConfigDDTTest.java`

---

### 📂 AGENTE 8: Alerta de Estoque
**Responsável**: Testar sistema de alertas de estoque

#### Endpoints a testar:
- `GET /api/inventory/alerts` - Listar alertas
- `POST /api/inventory/adjust` - Ajustar estoque
- `PUT /api/products/{id}/stock/alert` - Configurar alerta

#### Casos de teste:
| Código | Tipo | Descrição |
|--------|------|-----------|
| INV_CF_01 | CF | Estoque atualizado com sucesso |
| INV_CF_02 | CF | Alerta criado para produto |
| INV_FE_01 | FE | Estoque negativo retorna erro |
| INV_BC_01 | BC | Estoque mínimo (0) |
| INV_BC_02 | BC | Estoque máximo (99999) |
| INV_ER_01 | ER | Estoque insuficiente para venda |

#### Existing Tests:
- `InventoryControllerIntegrationTest.java`
- `InventoryServiceTest.java`

#### New Tests Needed:
- `StockAlertDDTTest.java`

---

### 📂 AGENTE 9: Blog
**Responsável**: Testar funcionalidades do blog

#### Endpoints a testar:
- `GET /api/blog/posts` - Listar posts
- `POST /api/blog/posts` - Criar post (Admin)
- `GET /api/blog/posts/{slug}` - Ver post
- `POST /api/blog/posts/{id}/comments` - Comentar
- `GET /api/blog/categories` - Listar categorias

#### Casos de teste:
| Código | Tipo | Descrição |
|--------|------|-----------|
| BLOG_CF_01 | CF | Criar post com dados válidos |
| BLOG_CF_02 | CF | Listar posts publicados |
| BLOG_CF_03 | CF | Adicionar comentário a post |
| BLOG_FE_01 | FE | Post sem título retorna 422 |
| BLOG_SI_01 | SI | XSS no conteúdo do post |

#### Existing Tests:
- `BlogControllerIntegrationTest.java`
- `BlogPostDDTTest.java`
- `BlogCommentDDTTest.java`

---

## 📦 Formato de Saída

### Cada Teste DDT Segue Estrutura:

```java
@ParameterizedTest
@MethodSource("cenarios")
@DisplayName("[{0}] {1}")
void nomeDoTeste(CenarioDTOcenario scenario) {
    // Arrange - given
    // Act - when
    // Assert - then
}

static Stream<Arguments> cenarios() {
    return Stream.of(
        Arguments.of(new Cenario("CF", "Caminho feliz", input, expected)),
        Arguments.of(new Cenario("FE", "Campo obrigatório", input, error)),
        // ...
    );
}
```

### Matriz de Dados (Record/Java):

```java
record ProductScenario(
    String code,
    String type,
    String description,
    ProductRequest input,
    int expectedStatus,
    String expectedErrorType
) {}
```

---

## ⚠️ Regras de Execução

1. **Cada agente cria testes ANTES da implementação** (TDD)
2. **Testes são a fonte da verdade** - implementação deve corrigir
3. **Validação individual**: `mvn test -Dtest=NomeDoTeste`
4. **Não fazer push com testes falhando**
5. **Atualizar cobertura no final**: `mvn jacoco:report`

---

## 📊 Meta de Cobertura

| Domínio | Linha Atual | Linha Meta | Branch Atual | Branch Meta |
|---------|-------------|------------|--------------|-------------|
| Products | ~60% | 90% | ~40% | 80% |
| Email | ~50% | 90% | ~30% | 80% |
| Subscriptions | ~40% | 90% | ~20% | 80% |
| Coupons | ~70% | 90% | ~50% | 80% |
| Shipping | ~60% | 90% | ~40% | 80% |
| Payment | ~55% | 90% | ~35% | 80% |
| Inventory | ~45% | 90% | ~30% | 80% |
| Blog | ~50% | 90% | ~30% | 80% |

---

## 📅 Cronograma Sugerido

| Semana | Agente | Domínio |
|--------|--------|---------|
| 1 | AGENTE 1 | Produtos e Variantes |
| 1 | AGENTE 2 | Email Triggers |
| 2 | AGENTE 3 | Assinatura Persistência |
| 2 | AGENTE 4 | Cupons |
| 3 | AGENTE 5 | Plans |
| 3 | AGENTE 6 | Frete |
| 4 | AGENTE 7 | Pagamento |
| 4 | AGENTE 8 | Estoque |
| 5 | AGENTE 9 | Blog |
| 5 | TODOS | Integração e Validação Final |

---

*Plano criado em: 2026-04-08*
*Status: PRONTO PARA EXECUÇÃO*   
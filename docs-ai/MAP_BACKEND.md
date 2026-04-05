# MAPA DE CONTEXTO: BACKEND - Ateliê Filhos de Aruanda

## 1. Objetivo do Projeto

Desenvolver uma API RESTful robusta, segura e profissional para um e-commerce de produtos artesanais, seguindo os princípios de **Clean Architecture** e **Domain-Driven Design (DDD)**, alinhados com as melhores práticas de mercado baseadas nas recomendações do Fabio Akita e padrões internacionais de desenvolvimento de software.

### 1.1 Metas Estratégicas

| Meta | Descrição | Métrica de Sucesso |
|------|-----------|-------------------|
| **Profissionalismo** | Código nível enterprise com padrões de mercado | Zero warnings no pre-push, 100% type safety |
| **Segurança** | Proteção completa de dados e endpoints | Todos os endpoints administrativos com @PreAuthorize |
| **Manutenibilidade** | Arquitetura escalável e testável | Cobertura de testes > 70%, Clean Architecture validation |
| **Performance** | Resposta rápida e eficiente | Cache, batch fetch, async processing |
| **Padronização** | RESTful estrito e consistente | 100% dos endpoints seguindo Richardson Maturity Model |

---

## 2. Stack Tecnológica

| Tecnologia | Versão | Propósito |
|------------|--------|-----------|
| **Java** | 21 | Linguagem principal com features modernas (Records, Pattern Matching) |
| **Spring Boot** | 3.2.1 | Framework principal (LTS 2024) |
| **Maven** | 3.11.0 | Gerenciamento de dependências e build |
| **PostgreSQL** | Latest | Banco de dados relacional enterprise |
| **Flyway** | - | Versionamento de banco de dados |
| **Spring Security** | 3.2.1 | Autenticação e autorização |
| **JWT (jjwt)** | 0.11.5 | Tokens stateless para autenticação |
| **MapStruct** | 1.5.5.Final | Mapeamento type-safe entre camadas |
| **Lombok** | - | Redução de boilerplate |
| **Caffeine** | - | Cache em memória de alta performance |
| **Bucket4j** | 8.7.0 | Rate limiting na API |
| **Springdoc OpenAPI** | 2.3.0 | Documentação Swagger/OpenAPI |
| **Testcontainers** | - | Testes de integração com banco isolado |
| **ArchUnit** | 1.2.1 | Validação de arquitetura via testes |
| **JaCoCo** | 0.8.11 | Cobertura de código |
| **REST Assured** | - | Testes de API REST |

---

## 3. Arquitetura (Clean Architecture Estrita)

### 3.1 Visão Geral das Camadas

```
┌─────────────────────────────────────────────────────────────────────┐
│                          API LAYER                                  │
│                   (Interface Adapters / Controllers)                │
│                                                                     │
│  ✅ Injeta APENAS: application/service/*                           │
│  ✅ Retorna: DTOs (nunca Domain Models)                            │
│  ✅ Tratamento de erro: GlobalExceptionHandler                    │
│  ❌ PROIBIDO: Importar infrastructure/* ou Entities                │
└─────────────────────────────────────────────────────────────────────┘
                              ↓
                              ↑
┌─────────────────────────────────────────────────────────────────────┐
│                       APPLICATION LAYER                            │
│                      (Use Cases / Services)                        │
│                                                                     │
│  ✅ Injeta: domain/*/gateway/* (Ports/Interfaces)                 │
│  ✅ Retorna: Domain Models (nunca DTOs)                            │
│  ✅ Transações: @Transactional                                      │
│  ❌ PROIBIDO: Importar api/* (DTOs, Controllers)                  │
│  ❌ PROIBIDO: Importar infrastructure/persistence/* (Entities)   │
└─────────────────────────────────────────────────────────────────────┘
                              ↓
                              ↑
┌─────────────────────────────────────────────────────────────────────┐
│                         DOMAIN LAYER                                │
│                    (Core Business / Entities)                      │
│                                                                     │
│  ✅ Contém: Domain Models, Ports (Gateway Interfaces), Events      │
│  ✅ Exceções de Domínio                                            │
│  ❌ PROIBIDO: Anotações Spring Data (@Entity, @Table)             │
│  ❌ PROIBIDO: Dependências de frameworks                          │
└─────────────────────────────────────────────────────────────────────┘
                              ↓
                              ↑
┌─────────────────────────────────────────────────────────────────────┐
│                      INFRASTRUCTURE LAYER                           │
│               (Frameworks / DB / External Services)                │
│                                                                     │
│  ✅ Implementação de Gateways (Jpa*Repository)                     │
│  ✅ Entidades JPA (*Entity.java)                                   │
│  ✅ Drivers de integração (MercadoPago, MelhorEnvio, etc.)        │
│  ✅ Segurança (JWT Filter, PasswordEncoder)                         │
└─────────────────────────────────────────────────────────────────────┘
```

### 3.2 Regras de Isolamento (CRÍTICO)

> ⚠️ **Violação destas regras causará falha no build e revisão.**

| Camada | Pode Importar | PROIBIDO Importar |
|--------|---------------|-------------------|
| **api/** | application/service/*, domain/*, api/*/dto/*, api/common/* | infrastructure/*, domain/persistence/* |
| **application/** | domain/*/gateway/*, domain/*/model/*, domain/exception/* | api/*, infrastructure/persistence/* |
| **domain/** | Apenas Java padrão (java.util, java.time) | Spring, JPA, external libraries |
| **infrastructure/** | domain/*/gateway/*, domain/*/model/* | api/*/controller/* |

---

## 4. Padrões de Projeto Aplicados

### 4.1 Padrões Corretos (Alinhados com Fabio Akita)

| Padrão | Implementação | Status |
|--------|--------------|--------|
| **Repository Pattern** | `domain/*/gateway/*Gateway.java` + `infrastructure/persistence/*/*Gateway.java` | ✅ Correto |
| **Service Layer** | `application/service/*` | ✅ Correto |
| **DTO Pattern** | `api/*/dto/*` (Request/Response separados) | ✅ Correto |
| **Mapper (MapStruct)** | `api/*/mapper/*Mapper.java` | ✅ Correto |
| **Gateway/Port** | Interfaces em domain, implementações em infrastructure | ✅ Correto |
| **Builder (Lombok)** | `@Builder` em Domain Models | ✅ Correto |
| **Strategy** | `application/service/fiscal/strategy/*` | ✅ Correto |
| **Factory** | `FiscalProviderFactory` | ✅ Correto |
| **Event-Driven** | `domain/*/event/*` | ✅ Correto |
| **JWT Stateless** | TokenProvider + JwtAuthenticationFilter | ✅ Correto |
| **RBAC** | Roles: ADMIN, EMPLOYEE, CUSTOMER | ✅ Correto |
| **Exception Handling** | GlobalExceptionHandler + Domain Exceptions | ✅ Correto |

### 4.2 Padrões Incorretos (Anti-Patterns a Eliminar)

| Anti-Pattern | Problema | Correção |
|--------------|----------|----------|
| **Map<String, Object>** | Quebra type safety, impede refactoring | Usar Records/DTOs tipados |
| **RuntimeException genérica** | Não tratável semanticamente | Exceções de domínio específicas |
| **catch(Exception) genérico** | Engole erros, debugging impossível | Exceções específicas + log |
| **Magic numbers (200, 201)** | Código frágil | Usar HttpStatus.CREATED |
| **Verbos REST em URL** | Viola Richardson Maturity Model | Substantivos, não verbos |
| **DTO na Application** | Viola Clean Architecture | Domain Models |
| **try/catch em Controller** | Acoplamento HTTP indevido | Delegar ao GlobalExceptionHandler |

---

## 5. RESTful API - Padrão Estrito

### 5.1 Verbos HTTP

| Verbo | Uso | Retorno |
|-------|-----|---------|
| **GET** | Consulta | 200 OK com recurso(s) |
| **POST** | Criação | 201 Created com Location header |
| **PUT** | Atualização total | 200 OK ou 204 No Content |
| **PATCH** | Atualização parcial | 200 OK ou 204 No Content |
| **DELETE** | Remoção | **204 No Content** (NUNCA 200 OK) |

### 5.2 URLs - Padrão de Nomenclatura

| Errado ✅ | Correto | Motivo |
|-----------|---------|--------|
| `/create-product` | `/products` | Substantivo, não verbo |
| `/update-order` | `/orders/{id}` | PUT no recurso |
| `/reset-password` | `/password-reset/confirm` | Substantivos |
| `/get-products` | `/products` | GET no recurso |
| `/cancel-order` | `/orders/{id}/status` | PATCH com body tipado |

### 5.3 Status Codes Obrigatórios

```java
// CORRETO - Usar constantes
return ResponseEntity.status(HttpStatus.CREATED).body(dto);
return ResponseEntity.noContent().build();

// ERRADO - Magic numbers
return ResponseEntity.status(201).body(dto);
return ResponseEntity.ok().build();
```

---

## 6. Testes - Padrão DDT (Data-Driven Testing)

### 6.1 Fluxo TDD - Testes Primeiro (OBRIGATÓRIO)

> ⚠️ **Os testes são desenvolvidos ANTES da implementação. Os testes IRÃO FALHAR até que a lógica seja implementada.**

```
1. ESCREVER TESTE   → Criar teste conforme MAP_SPEC.md (irão falhar)
2. EXECUTAR         → mvn test → DEVE FALHAR (lógica não implementada)
3. IMPLEMENTAR      → Desenvolver lógica de negócio
4. EXECUTAR         → mvn test → DEVE PASSAR
5. REFATORAR       → Se necessário, mantendo testes passando
```

### 6.2 Estrutura de Testes

| Tipo | Localização | Frameworks |
|------|-------------|------------|
| **Unitários** | `src/test/java/.../application/service/` | JUnit 5 + Mockito |
| **Integração** | `src/test/java/.../infrastructure/persistence/` | Testcontainers |
| **E2E/API** | `src/test/java/.../api/` | REST Assured |
| **Arquitetura** | `src/test/java/.../architecture/` | ArchUnit |

### 6.2 DDT Estritamente Tipado

```java
// CORRETO - DTO tipado com expectedErrorType e securityLevel
public record CheckoutTestCase(
    String testName,
    CheckoutProcessRequest request,
    HttpStatus expectedStatus,
    String expectedErrorType,      // Campo obrigatório DDT
    SecurityLevel securityLevel    // Campo obrigatório DDT
) {}
```

---

## 7. Domínios Principais (Silos)

| Domínio | Descrição | Pacotes Principais |
|---------|-----------|-------------------|
| **admin** | Gestão administrativa e tenant | api/admin, application/service/admin |
| **auth** | Autenticação, JWT, oauth | api/auth, domain/auth, infrastructure/security |
| **blog** | Artigos, categorias, comentários | api/blog, domain/blog |
| **catalog** | Produtos, categorias, variantes | api/catalog, domain/catalog, application/service/catalog |
| **checkout & cart** | Carrinho e finalização | api/checkout, api/cart, domain/cart |
| **fiscal** | Notas fiscais (Bling, Tiny, eNotas) | application/service/fiscal/strategy |
| **marketing** | Cupons, campanhas, carrinho abandonado | api/marketing, domain/marketing |
| **order** | Pedidos e gestão | api/order, domain/order |
| **payment** | Mercado Pago, cartões, PIX | api/payment, domain/payment, infrastructure/payment |
| **shipping** | Frete, MelhorEnvio | api/shipping, domain/shipping |
| **subscription** | Assinaturas recorrentes | api/subscription, domain/subscription |

---

## 8. Regras de Negócio Importantes

### 8.1 Integridade de Catálogo

- **Variante Principal:** Todo produto deve ter exatamente uma variante `isMain = true`
- **Sucessão Automática:** Se variante principal for removida, próxima ativa assume
- **Campos Obrigatórios:**
  - Produto: `category_id`
  - Variante: `name`, `price`
  - Variante Principal: `weight`, `dimensions` (para frete)

### 8.2 Segurança Financeira (CRÍTICO)

> **BACKEND É A ÚNICA FONTE DA VERDADE**
> 
> - Preços, fretes e descontos NUNCA confiáveis do frontend
> - Recálculo OBRIGATÓRIO no backend antes da persistência
> - Divergências devem gerar WARN log + valor do backend prevalece

### 8.3 Limites de Desconto

- Cupons percentuais: máximo **50%** do valor total
- Cupons fixos: não pode reduzir mais de **50%** do carrinho

---

## 9. Infraestrutura e Configuração

### 9.1 Ambientes

| Ambiente | Valor no Config | Descrição |
|----------|-----------------|-----------|
| **Test** | `TEST` | Testes automatizados |
| **Production** | `PRODUCTION` | Produção (Brasil) |

### 9.2 Configurações Sensíveis

- **Credenciais:** Armazenadas no Banco de Dados (não no .env)
- **.env:** Apenas variáveis de infraestrutura estática

---

## 10. Fluxo para Nova Feature

```
1. DOMAIN          → Criar interface em domain/[feature]/[Feature]Repository.java
2. DOMAIN MODEL    → Criar Domain Models em domain/[feature]/model/
3. TESTES          → Escrever testes unitários (devem falhar)
4. INFRASTRUCTURE → Criar Entity em infrastructure/persistence/[feature]/
5. IMPLEMENTATION  → Criar Jpa[Feature]Repository em infrastructure/persistence/
6. APPLICATION     → Criar [Feature]Service em application/service/
7. TESTS           → Executar testes até passar
8. API             → Criar DTOs em api/[feature]/dto/
9. API             → Criar Controller em api/[feature]/
10. TESTS          → Validar com REST Assured
```

---

## 11. Critérios de Qualidade (Build Guard)

O projeto **NÃO** será considerado concluído até que:

| Critério | Comando | Meta |
|----------|---------|------|
| Compilação | `mvn clean compile` | 0 erros |
| Testes | `mvn test` | 100% passar |
| Arquitetura | `CleanArchitectureTest` | 0 violações |
| Pre-push | `./pre-push.sh` | 0 erros |
| TypeScript | `npm run typecheck` (frontend/dashboard) | 0 erros |
| TypeScript | `npm run typecheck` (frontend/loja) | 0 erros |

---

## 12. Referências e Padrões

- **Fabio Akita** - Clean Architecture, DDD, Software Craftsmanship
- **Richardson Maturity Model** - Níveis de maturidade REST
- **Martin Fowler** - Patterns of Enterprise Application Architecture
- **Eric Evans** - Domain-Driven Design
- **Robert C. Martin (Uncle Bob)** - SOLID, Clean Code
- **OWASP** - Security Best Practices

---

*Este documento deve ser atualizado sempre que houver mudança significativa na arquitetura ou padrões do projeto.*
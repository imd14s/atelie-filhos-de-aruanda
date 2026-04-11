# 🧠 Memória do Projeto: Estabilização de Backend (Checkpoint 4)

Este documento registra as decisões técnicas, causas raiz e padrões adotados para resolver as falhas sistêmicas de integração e DDT.

## 1. NullPointerException no `SecurityValidator`

### O Problema
Cerca de 63 testes nos clusters de Catálogo e Pedidos falhavam com `NullPointerException` ao tentar invocar o `SecurityValidator`.

### Causa Raiz
*   **Falha do `@InjectMocks`:** O Mockito falhava em injetar o dependente `SecurityValidator` em construtores gerados pelo Lombok (`@RequiredArgsConstructor`) devido à complexidade (10+ parâmetros) e duplicidade de declarações de campos nos testes.
*   **Conflito de Instanciação:** Alguns testes instanciavam o serviço manualmente no `@BeforeEach`, mas o `@InjectMocks` criava uma instância fantasma antes, causando inconsistência no estado do mock.

### Solução Adotada (O Padrão "Constructor-First")
*   **Remoção do `@InjectMocks`:** Eliminamos a anotação para evitar injeção mágica e imprevisível.
*   **Instanciação Manual:** Todos os serviços agora são instanciados manualmente via `new Service(...)` no método `setUp()`.
*   **Benefício:** Isso garante que qualquer nova dependência adicionada ao serviço cause um erro de compilação imediato no teste, forçando o desenvolvedor a mocká-la explicitamente.

---

## 2. Erro de Contexto em `AdminPaymentController`

### O Problema
Os testes de `AdminPaymentController` (Integration e DDT) apresentavam falha catastrófica: `IllegalState ApplicationContext failure threshold (1) exceeded`.

### Causa Raiz
*   **Excesso de Beans:** O uso de `@SpringBootTest` carregava o contexto completo (banco, fila, segurança real), o que estourava o limite de memória ou falhava por falta de variáveis de ambiente.
*   **Dependências de Infra:** O `GlobalExceptionHandler` exigia um `MeterRegistry` funcional para métricas. O uso de um mock simples (`@MockBean MeterRegistry`) causava NPEs internos no handler.

### Solução Adotada
*   **Migração para `@WebMvcTest`:** Restringimos o teste apenas à camada Web.
*   **Security Context:** Importamos explicitamente `SecurityConfig.class` e `AuthenticationConfig.class`, mockando apenas os provedores de token.
*   **SimpleMeterRegistry:** Empregamos um `SimpleMeterRegistry` real via `@TestConfiguration` interno para permitir que o `GlobalExceptionHandler` funcione sem mocks quebrados.

---

## 3. Padrão DDT (Data-Driven Testing)

*   **Isolamento:** Adicionamos `Mockito.reset(service)` em testes parametrizados para garantir que stubs de um cenário não contaminem o próximo.
*   **Cobertura:** Garantimos que cenários de segurança (XSS/SQLi) sejam validados via stubs específicos no `SecurityValidator`.

---
> [!TIP]
> **Regra de Ouro:** Se adicionar uma dependência a um serviço, atualize o construtor manual em todos os testes correspondentes. Nunca confie 100% no `@InjectMocks` para serviços complexos.
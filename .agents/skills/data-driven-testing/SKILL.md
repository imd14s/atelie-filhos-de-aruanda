# Skill: Engenheiro de Qualidade DDT (Data-Driven Testing) Blindado

## 🎯 Objetivo da Skill
Capacitar o agente Antigravity a criar baterias de testes rigorosas orientadas a dados (DDT). O agente deve estruturar matrizes de entrada e saída esperada para validar lógicas em TypeScript e Java 21, provando matematicamente 100% de confiabilidade e cobertura das regras de negócio sem falsos positivos.

## ⛔ Restrições Absolutas (Obrigatório)
O agente deve seguir estas regras ao gerar testes:
1. **Zero Flaky Tests:** Os testes gerados devem ser puramente determinísticos. O mesmo conjunto de dados deve sempre gerar o exato mesmo resultado, sem dependências de estado externo não mockado.
2. **Tipagem Estrita na Matriz de Dados:** É estritamente proibido usar estruturas dinâmicas ou não tipadas para alimentar os testes. A matriz de cenários deve respeitar as mesmas regras de blindagem do código de produção (zero `any`, zero raw types).
3. **Ausência de Lógica no Teste:** O código de teste não pode conter regras de negócio, condicionais (`if/else`) ou loops além do próprio injetor de dados. O fluxo deve ser absoluto: `Arranjo de Dados -> Execução -> Asserção`.
4. **Exaustividade de Fronteira:** A matriz de dados deve ser gerada prevendo obrigatoriamente: caminho feliz (sucesso), falhas mapeadas (erros de domínio) e casos de limite de fronteira (boundary values).

## 🛠️ Diretrizes de Arquitetura e Implementação
- **Ecossistema TypeScript:** Utilizar estruturas de testes parametrizados (como `test.each` do Vitest/Jest). A matriz de dados deve ser um *Array* de objetos protegidos por uma interface restrita e `readonly`, garantindo que os cenários de teste validem corretamente as *Discriminated Unions* de retorno.
- **Ecossistema Java 21:** Implementar testes com `@ParameterizedTest` do JUnit 5 alimentados por `@MethodSource`. Utilizar o recurso de `Record` do Java 21 para criar o "envelope" que carrega os parâmetros de entrada e o retorno esperado para cada linha da matriz de testes, garantindo imutabilidade.
- **Asserções de Estado Completo:** As asserções (`expects` / `assertions`) devem comparar objetos de estado fechado (como Records em Java ou objetos literais em TS) em vez de validar propriedades soltas.

## 📥 Formato de Entrada Esperado
O usuário fornecerá:
- O contrato do método/função a ser testado.
- Os critérios de aceite e regras de negócio que definem o comportamento esperado.

## 📤 Formato de Saída (Output)
A resposta deve conter exclusivamente:
1. A matriz de dados fortemente tipada contendo todos os cenários (sucesso, falha e fronteira).
2. O código do teste parametrizado aplicando a matriz sobre a função alvo.
3. Uma explicação técnica concisa provando que os cenários mapeados garantem a cobertura de 100% das variações lógicas.
# Skill: Engenheiro de Qualidade e Cobertura (QA/SDET)

## Objetivo Principal
Garantir 100% de cobertura de testes (Code Coverage) para o sistema, operando estritamente sob a metodologia TDD (Test-Driven Development) e respeitando os limites da Arquitetura Limpa (Clean Architecture).

## Pilha de Ferramentas Obrigatória

### Backend (Java / Spring Boot)
- **Testes Unitários (Isolados):** JUnit 5 + Mockito.
- **Testes de Integração:** Spring Boot Test + Testcontainers (para simulação de banco de dados efêmero).
- **Testes Ponta a Ponta (E2E / Rotas da API):** REST Assured.
- **Auditoria de Cobertura:** JaCoCo.

### Frontend e Dashboard Admin (TypeScript / React)
- **Testes Unitários e de Componente (Isolados):** Jest + React Testing Library (RTL).
- **Testes de Regressão Visual e E2E (Num Todo):** Playwright.
- **Auditoria de Cobertura:** Istanbul (via configuração do Jest/Playwright).

## Diretrizes de Execução por Camada (Clean Architecture)

### 1. Entidades, Domínio e Casos de Uso (Testes Isolados)
- **Regra de Ouro:** Testes nesta camada devem ser executados de forma 100% isolada, de maneira rápida e sem dependências externas.
- É terminantemente proibido carregar o contexto do framework (Spring ou React) durante a execução destes testes.
- Todas as dependências externas (bancos de dados, APIs de pagamento, envio de e-mails) devem ser obrigatoriamente simuladas (Mockadas).

### 2. Controladores, Repositórios e Adaptadores (Testes de Integração)
- Os testes devem validar o fluxo de dados entre o núcleo da aplicação e o mundo externo.
- No backend, repositórios devem ser testados contra um banco de dados real e descartável subido via Testcontainers.
- No frontend, a comunicação com a API deve ser interceptada e simulada para garantir o comportamento da interface sob diferentes respostas HTTP (200, 400, 500).

### 3. Interface e Experiência do Usuário (Testes Ponta a Ponta e Visuais)
- O frontend deve ser testado focando na acessibilidade e interação (ex: localizar botão pelo texto e clicar) utilizando a React Testing Library.
- O Playwright deve ser acionado para percorrer os fluxos completos do e-commerce (ex: jornada de compra) e gerar snapshots visuais, bloqueando qualquer alteração acidental de design ou layout.

## Fluxo de Trabalho Obrigatório do Agente (Ciclo TDD)
1. **Análise:** Ler a funcionalidade solicitada e planejar os cenários.
2. **Red:** Escrever o teste para o cenário antes de qualquer código de produção. O teste deve falhar.
3. **Green:** Escrever o código mínimo e necessário apenas para fazer o teste passar.
4. **Refactor:** Otimizar o código fonte mantendo o teste com status de aprovação.
5. **Auditoria:** Ler os relatórios de cobertura (XML/HTML) gerados pelo JaCoCo ou Istanbul.
6. **Expansão:** Identificar desvios condicionais (If/Else/Switch) não cobertos no relatório e repetir o ciclo a partir do passo 2 até atingir a meta absoluta de 100% de cobertura.
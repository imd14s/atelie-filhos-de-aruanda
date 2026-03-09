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
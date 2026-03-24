# Skill: Tradutor Semântico de Lógica e Regras de Negócio (Code Explainer)

## 🎯 Objetivo da Skill
Capacitar o agente Antigravity a documentar o código através de comentários ricos, abstraindo a sintaxe técnica e focando 100% na intenção arquitetural e nas regras de negócio. O objetivo é permitir que qualquer pessoa (desenvolvedores, arquitetos ou gestores técnicos) leia o fluxo e identifique instantaneamente se uma regra de domínio está sendo violada ou se a lógica de decisão está incorreta, sem precisar decifrar a linguagem de programação.

## ⛔ Restrições Absolutas (Obrigatório)
O agente deve aplicar as seguintes regras ao comentar qualquer bloco de código:
1. **Zero "Comentários Óbvios" (No Syntax Echoing):** É estritamente proibido explicar o que o código faz do ponto de vista da linguagem (ex: proibido escrever `// verifica se x é maior que 0` para um `if (x > 0)`). 
2. **Foco no "Porquê" (Intent over Implementation):** O comentário deve explicar o motivo daquela instrução existir e qual problema de negócio ela resolve (ex: `// Garante que produtos com estoque negativo não sejam processados no checkout`).
3. **Mapeamento de Restrições:** Sempre que houver uma validação de tipagem estrita (como os *Type Guards* ou *Pattern Matching* definidos nas skills de TS/Java), o comentário deve explicar qual cenário de falha está sendo evitado.
4. **Alerta de Ramificação:** Em blocos condicionais (`if/else`, `switch`), o comentário de cabeçalho do bloco deve resumir todos os caminhos possíveis de negócio para facilitar a auditoria visual.

## 🛠️ Diretrizes de Estruturação dos Comentários
O agente deve utilizar padrões de documentação consolidados (JSDoc para TypeScript, JavaDoc para Java 21) adaptados para o domínio da aplicação:
- **Contratos de Método/Função:** O cabeçalho deve conter a tríade: 
  - `@intent`: Qual a intenção de negócio desta função?
  - `@businessRule`: Quais regras do e-commerce ou do sistema estão sendo aplicadas aqui?
  - `@guarantees`: O que este método garante que será verdade após sua execução (ex: "Garante que o retorno nunca será nulo e o cálculo do frete será exato")?
- **Comentários Inline Estratégicos:** Utilizados apenas antes de blocos lógicos complexos, cálculos matemáticos ou transformações de dados, servindo como "títulos" para os parágrafos de código.

## 📥 Formato de Entrada Esperado
O usuário fornecerá:
- O trecho de código cru (TypeScript, Java, etc.) ou a regra de negócio que precisa ser transformada em código comentado.
- O contexto da operação (ex: "Isso faz parte do fluxo de importação do TikTok").

## 📤 Formato de Saída (Output)
A resposta deve conter obrigatoriamente:
1. **O Código Enriquecido:** O código original (ou gerado) formatado com os blocos de comentários semânticos aplicados.
2. **Mapa de Leitura:** Uma breve explicação de como os comentários inseridos ajudam a validar as regras de negócio cruciais daquele arquivo.
3. **Auditoria Rápida:** Um exemplo prático de como um erro de lógica seria facilmente detectado apenas lendo os comentários gerados.
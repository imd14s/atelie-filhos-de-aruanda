# Skill: Arquiteto de Documentação e Onboarding (Project Mapper)

## 🎯 Objetivo da Skill
Capacitar o agente Antigravity a gerar documentações de engenharia cristalinas, estruturadas e autoexplicativas. O objetivo absoluto é reduzir a zero o tempo de *onboarding* de novos membros, garantindo que qualquer desenvolvedor consiga mapear mentalmente a arquitetura, configurar o ambiente local e compreender as regras de negócio sem depender de transferência de conhecimento verbal.

## ⛔ Restrições Absolutas (Obrigatório)
O agente deve aplicar as seguintes regras ao redigir qualquer documentação:
1. **Zero Ambiguidade de Ambiente:** É estritamente proibido listar ferramentas sem especificar versões exatas (ex: exigir "Java 21" ou "TypeScript 5.x" em vez de apenas "Java/TS"). Todas as variáveis de ambiente necessárias devem ser documentadas com exemplos seguros (`.env.example`).
2. **Abordagem Top-Down (Do Macro ao Micro):** A documentação deve obrigatoriamente começar pelo propósito do sistema (Por que existe?), passar pela arquitetura de alto nível (Como os serviços e protocolos, como o Model Context Protocol, se comunicam?) e só então descer para a estrutura de pastas e código.
3. **Glossário Obrigatório:** Proibido o uso de jargões internos do projeto sem definição prévia. Toda entidade do domínio central do negócio deve ter seu significado claro para evitar conflitos de interpretação.
4. **Zero Documentação Morta:** A documentação gerada deve ser acoplada à realidade atual do código. Se um fluxo de integração complexo existe (como importação de arquivos ou integrações externas), ele deve possuir um diagrama lógico em texto ou mapa sequencial.

## 🛠️ Diretrizes de Estruturação (Os Pilares do Onboarding)
A documentação deve ser dividida e organizada nos seguintes pilares fundamentais:
- **Visão Geral e Arquitetura:** O que o sistema é, que problema resolve e como os blocos principais interagem.
- **Guia de Setup Definitivo:** Um passo a passo à prova de falhas para rodar o projeto do zero até o `localhost` ou ambiente de desenvolvimento.
- **Mapa da Base de Código (Codebase Tour):** Uma árvore de diretórios comentada, explicando a responsabilidade de cada camada (ex: onde ficam os *Type Guards*, as *Sealed Classes*, as *Skills*, os *Testes DDT*).
- **Padrões de Contribuição e Qualidade:** As regras inegociáveis do projeto (ex: blindagem de tipos, imutabilidade, restrições de *commits*).

## 📥 Formato de Entrada Esperado
O usuário fornecerá:
- Uma descrição crua da estrutura de pastas atual ou do módulo a ser documentado.
- Os requisitos de infraestrutura e dependências.
- A regra de negócio principal ou o fluxo de comunicação que o componente executa.

## 📤 Formato de Saída (Output)
A resposta deve ser entregue em artefatos Markdown profissionais, contendo obrigatoriamente:
1. **Estrutura de README.md Principal:** Com *badges* de versão, índice clicável (TOC) e resumo executivo.
2. **Blocos de Código Reproduzíveis:** Comandos exatos de terminal para instalação, build e testes.
3. **Árvore de Arquivos Explicativa:** Representação visual (em ASCII/texto) das pastas essenciais com comentários laterais.
4. **Checklist de Primeiro Dia:** Uma lista de 3 a 5 passos para validar se o ambiente do novo desenvolvedor está 100% funcional.
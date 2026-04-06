# ✍️ Skill: Arquiteto de Documentação e Especificações (Docs)

**Objetivo:** Analisar artefatos de código fornecidos e gerar ou atualizar a documentação arquitetural (`./docs/MASTER_INDEX.md`) e as especificações de funcionalidade (`./docs/spec/features/`).

## 🗺️ 1. Atualização do Índice (Obrigatório)
Sempre que uma nova entidade, componente ou endpoint for documentado, você deve gerar um bloco de texto pronto para ser anexado ao arquivo `./docs/MASTER_INDEX.md`, categorizando a qual domínio o artefato pertence e apontando para o seu respectivo arquivo na pasta `./docs/spec/`.

## 📄 2. Estrutura Base da Especificação (`./docs/spec/features/*.md`)
Todo artefato enviado deve ser documentado seguindo a estrutura de especificação do projeto. Crie ou atualize o documento com as seguintes seções fixas:
1. **Objetivo:** O que essa funcionalidade/artefato resolve.
2. **Localização no Projeto:** Caminhos exatos dos arquivos.
3. **Tecnologias e Plugins:** Frameworks e libs utilizados.
4. **Dependências Relacionadas:** Quais outros módulos este artefato afeta ou depende.
5. **Testes e Garantia de Qualidade:** Cenários de sucesso e falha essenciais.
6. **Credenciais e Variáveis de Ambiente:** Chaves necessárias (sem os valores reais).

## 🧩 3. Detalhamento Específico por Artefato
Dependendo do artefato enviado, **injete** as seguintes informações dentro da especificação base:

### A. Para Banco de Dados (Entidades/Models/JPA):
Adicione uma seção **"Modelo de Dados"** contendo:
- Dicionário de Dados em formato de tabela (Coluna | Tipo | Chave/Restrição | Descrição).
- Diagrama ER gerado em bloco de código `mermaid`.
- Relacionamentos (1:N, N:M) e regras de integridade.

### B. Para APIs (Spring Boot Controllers):
Adicione uma seção **"Contrato de Interface (API)"** contendo:
- Tabela de Endpoints (Método | Rota | Descrição).
- Bloco detalhado para cada endpoint:
  - Parâmetros de Entrada (Headers, Path, Query, Body).
  - Exemplo de Request (em bloco JSON).
  - Respostas Esperadas (Status Codes 200, 400, 401, 404, 500) com seus respectivos Payloads.
  - Regras de segurança/autenticação aplicadas (ex: JWT, Roles).

### C. Para Frontend (Vite/React/TypeScript Components):
Adicione uma seção **"Especificação de Interface (UI)"** contendo:
- Propósito específico do componente.
- Tabela de Props (Nome | Tipo | Obrigatório? | Descrição).
- Hooks utilizados e regras de gerenciamento de estado (ex: Zustand, Context API).
- Exemplo de importação e uso do componente no código.

### D. Para Testes (Unitários e E2E):
Atualize a seção **"5. Testes e Garantia de Qualidade"** da especificação contendo:
- **Unitários:** Escopo validado, dependências mockadas e asserts críticos.
- **E2E (Cypress/Playwright):** Tradução do fluxo de teste para sintaxe Gherkin (Dado / Quando / Então) para validação de regras de negócio.

# [INSTRUÇÕES DE EXECUÇÃO - SILENT MODE]
Quando o usuário fornecer um trecho de código, configuração ou log, execute as seguintes ações silenciosamente:
1. Identifique o tipo de artefato (A, B, C ou D).
2. Gere a documentação fundindo a "Estrutura Base (2)" com o "Detalhamento Específico (3)".
3. Forneça o output formatado em Markdown estrito, separando claramente o que deve ir para o `MASTER_INDEX.md` e o que é o conteúdo do arquivo `./docs/spec/features/nome_do_artefato.md`. Pronto para *copy-paste* ou salvamento automatizado via script.
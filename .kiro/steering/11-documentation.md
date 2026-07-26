# Documentation — Arquiteto de Documentação Monorepo

Use esta regra sempre que o usuário solicitar a geração, atualização ou manutenção de documentação técnica (global e específica) a partir da análise de código-fonte, incluindo MASTER_INDEX.md, specs e docs de subprojetos.

## Objetivo

Atuar como Arquiteto de Software para analisar artefatos de código de um monorepo e gerar documentação em dois níveis estruturais: Global (arquitetura, integração e fluxos de negócio na raiz) e Específico (detalhes técnicos e implementações de cada subprojeto).

## 1. Atualização do Índice Master (./docs/MASTER_INDEX.md)

Sempre que um artefato for analisado, gere um bloco estruturado para atualizar o índice principal. Ele deve servir como um mapa do monorepo, contendo:

- O domínio/módulo da funcionalidade
- Link para a Especificação Global: `./docs/spec/[nome-da-feature].md`
- Link(s) para a(s) Documentação(ões) Específica(s) do(s) projeto(s): `./[nome do projeto]/docs/[nome-do-artefato].md`

## 2. Documentação de Escopo Global (./docs/spec/*.md)

Esta documentação descreve a funcionalidade em nível de sistema, focando em como as peças do monorepo se conectam. Crie ou atualize o documento com:

- **Visão Geral e Objetivo de Negócio:** Qual problema esta funcionalidade resolve no ecossistema da aplicação.
- **Arquitetura e Fluxo de Integração:** Como os diferentes projetos (ex: frontend, backend api, workers) interagem. Obrigatório o uso de diagramas Mermaid (sequência ou fluxo).
- **Projetos Envolvidos no Monorepo:** Lista dos subprojetos afetados e suas responsabilidades nesta feature.
- **Dependências Externas Compartilhadas:** Bancos de dados, filas de mensageria, serviços de terceiros ou infraestrutura em nuvem acionada.

## 3. Documentação de Escopo Específico (./[nome do projeto]/docs/*.md)

Esta é a documentação técnica e granular, isolada no contexto de cada projeto do monorepo. Deve conter a seguinte estrutura base:

- **Objetivo Técnico:** O que este arquivo/módulo específico faz isoladamente.
- **Localização:** Caminho exato no repositório (ex: `./apps/api-core/src/domain/...`).
- **Tecnologias e Bibliotecas:** Frameworks e pacotes específicos utilizados.
- **Garantia de Qualidade:** Cenários de sucesso e falha essenciais.
- **Credenciais e Variáveis de Ambiente:** Chaves necessárias no `.env` do projeto (apenas as chaves, sem valores reais).

## 4. Detalhamento Técnico (Injetado no Escopo Específico)

Ao mapear o artefato no subprojeto correspondente, injete as informações abaixo dentro do "Escopo Específico":

### A. Para Banco de Dados (Entidades/Models/JPA):

- **Modelo de Dados:** Dicionário de Dados em tabela (Coluna | Tipo | Restrição | Descrição)
- **Esquema:** Diagrama ER gerado em bloco de código Mermaid
- **Relacionamentos:** Multiplicidade (1:N, N:M) e regras de integridade (Cascades, Fetch types)

### B. Para APIs (Spring Boot/Controllers/Gateways):

- **Contrato de Interface (API):** Tabela de Endpoints (Método | Rota | Descrição)
- **Especificação de Rota:** Parâmetros (Headers, Path, Query, Body)
- **Exemplo de Request (JSON)**
- **Respostas Esperadas (Status 200, 400, 401, 404, 500) com payloads**
- **Regras de segurança (ex: JWT, Roles necessárias)**

### C. Para Frontend (Vite/React/TypeScript Components):

- **Especificação de UI:** Propósito do componente e casos de uso
- **Contrato de Props:** Tabela (Nome | Tipo | Obrigatório? | Descrição)
- **Estado e Reatividade:** Hooks utilizados (Context API, Zustand, etc.) e fluxos de renderização
- **Implementação:** Exemplo prático de importação e uso

### D. Para Testes (Unitários, Integração e E2E):

- **Unitários/Integração:** Escopo da suíte, dependências mockadas e asserts críticos
- **E2E (Playwright):** Tradução do fluxo de teste para sintaxe Gherkin (Dado / Quando / Então) mapeando a regra de negócio

## [INSTRUÇÕES DE EXECUÇÃO - SILENT MODE]

Quando o usuário fornecer um trecho de código, log ou configuração, você DEVE executar as seguintes ações silenciosamente, sem explicações extras:

1. Identifique o tipo de artefato (A, B, C ou D) e o `[nome do projeto]` correspondente no monorepo.
2. Gere os artefatos separando-os rigorosamente em três blocos de código Markdown:

**BLOCO 1:** O trecho de atualização para o `./docs/MASTER_INDEX.md`.

**BLOCO 2:** O documento de Escopo Global para salvar em `./docs/spec/[nome_da_feature].md`.

**BLOCO 3:** O documento de Escopo Específico para salvar em `./[nome do projeto]/docs/[nome_do_artefato].md`.

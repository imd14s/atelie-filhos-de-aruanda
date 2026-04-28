# Projeto Backend Ateliê Filhos de Aruanda

## Requisitos Técnicos e Auditoria

- [x] **Auditoria de Infraestrutura**: Sincronização entre modos "Produtos" e "Variantes".
- [x] **Persistência Real**: Informações puxadas diretamente do banco de dados (H2/SQL).
- [x] **Testes de Integração (DDT)**: Validação de persistência e filtros reais (Substituição de Mocks).
- [x] **Modo Produto (Agrupado)**:
    - [x] Exibição de variante principal (Título, Nome, SKU, Preço, **Descrição**).
    - [x] Quantidade total consolidada das variantes.
    - [x] Pesquisa por Nome e SKU.
- [x] **Modo Variante (Individual)**:
    - [x] Listagem global de todas as variantes (`GET /api/products/variants`).
    - [x] Informações individuais (Nome, SKU próprio, Estoque individual).
    - [x] Filtros independentes respeitados por variante.
- [x] **Filtros Adicionais**:
    - [x] Filtro "Sem Estoque".
    - [x] Filtro "Estoque abaixo de 10".
    - [x] Ordenação (Menor para Maior / Maior para Menor).
- [x] **Validação Final**:
    - [x] Sincronização da UI (Dashboard) com o novo endpoint de variantes.

---

## Checkpoints de Qualidade
- [x] Todos os testes de integração passando (`mvn test`).
- [x] Zero violações de Checkstyle e PMD.
- [x] Documentação de Spec atualizada (`docs/spec/catalog.md`).

**Auditoria de Estabilização Final**: O sistema foi submetido a uma auditoria rigorosa que corrigiu a poluição visual nos títulos, garantiu a exibição da **descrição da variante principal** e estabilizou a transição entre os modos de visualização. A normalização de IDs e a centralização da lógica no Backend garantem a integridade dos dados e a confiabilidade das ações administrativas no Ateliê Filhos de Aruanda.

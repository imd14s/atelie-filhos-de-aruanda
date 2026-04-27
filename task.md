# Projeto Backend Ateliê Filhos de Aruanda

## Requisitos Técnicos e Auditoria

- [x] **Auditoria de Infraestrutura**: Sincronização entre modos "Produtos" e "Variantes".
- [x] **Persistência Real**: Informações puxadas diretamente do banco de dados (H2/SQL).
- [x] **Testes de Integração (DDT)**: Validação de persistência e filtros reais (Substituição de Mocks).
- [x] **Modo Produto (Agrupado)**:
    - [x] Exibição de variante principal (Título, Nome, SKU, Preço).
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

**Nota Final**: O sistema atingiu um estado de estabilização robusto após a implementação dos testes de integração baseados em DDT (Data-Driven Testing) e a consolidação do endpoint global de variantes. A transição para a persistência real via H2 eliminou inconsistências entre a camada de dados e a interface, garantindo que o catálogo do Ateliê Filhos de Aruanda opere com precisão absoluta em ambos os modos de visualização.
# Backend — Promoções da Home

## Objetivo Técnico

Implementar, em Clean Architecture, o domínio de promoções: criação com nome/slug único,
renomeação estável, ordenação dos carrosséis, curadoria de variantes e APIs pública/administrativa.

## Localização

| Camada | Caminho |
|--------|---------|
| Domínio | `src/main/java/com/atelie/ecommerce/domain/promotion/` |
| Aplicação | `src/main/java/com/atelie/ecommerce/application/dto/promotion/`, `application/service/promotion/` |
| API | `src/main/java/com/atelie/ecommerce/api/promotion/`, `api/admin/AdminPromotionController.java` |
| Infraestrutura | `src/main/java/com/atelie/ecommerce/infrastructure/persistence/promotion/` |
| Migration | `src/main/resources/db/migration/V15__create_promotions.sql` |

## Tecnologias

Spring Boot 3, Spring Data JPA, Flyway, Lombok, Bean Validation, JUnit 5, Mockito, MockMvc.

## Modelo de Dados

| Tabela | Colunas principais | Relacionamentos |
|--------|--------------------|-----------------|
| `promotions` | `id`, `name`, `slug` (UNIQUE), `position`, `created_at`, `updated_at` | 1:N com `promotion_items` |
| `promotion_items` | `id`, `promotion_id`, `variant_id`, `position`, `created_at` | N:1 com `promotions` (CASCADE) e `product_variants` (CASCADE) |

```mermaid
erDiagram
    PROMOTIONS ||--o{ PROMOTION_ITEMS : possui
    PRODUCT_VARIANTS ||--o{ PROMOTION_ITEMS : referencia
    PROMOTIONS {
        uuid id PK
        varchar name
        varchar slug UK
        integer position
    }
    PROMOTION_ITEMS {
        uuid id PK
        uuid promotion_id FK
        uuid variant_id FK
        integer position
    }
```

`UNIQUE (promotion_id, variant_id)` impede a mesma variante duas vezes no mesmo carrossel.
Não há flag `ativo`: a visibilidade é calculada a partir dos itens e do estado da variante.

## Contrato de Interface (API)

| Método | Rota | Descrição |
|--------|------|-----------|
| GET | `/api/home/promotions` | Promoções com itens ativos, na ordem da Home |
| GET | `/api/home/promotions/{slug}` | Promoção pública por slug (404 se não encontrada/vazia) |
| GET | `/api/admin/promotions` | Lista completa para o painel |
| POST | `/api/admin/promotions` | Cria com `{ "name": "..." }` → 201 |
| PUT | `/api/admin/promotions/{id}` | Renomeia com `{ "name": "..." }` → 200 |
| DELETE | `/api/admin/promotions/{id}` | Exclui → 204 |
| PATCH | `/api/admin/promotions/reorder` | `{ "promotionIds": [...] }` → 200 |
| PUT | `/api/admin/promotions/{id}/items` | `{ "variantIds": [...] }` → 200 |
| GET | `/api/admin/promotions/candidates?q=&page=&size=` | Variantes candidatas (same filtro dos destaques) |

### Segurança

- Rotas `/api/home/**` são públicas (sem alteração no `SecurityConfig`).
- Rotas `/api/admin/promotions/**` exigem `hasRole('ADMIN')` via `@PreAuthorize` no controller.
- Controllers retornam somente DTOs; entidades JPA não vazam para a API.

### Respostas de erro

| Situação | Status |
|----------|--------|
| Nome em branco / > 120 caracteres | 422 (validação Bean Validation) |
| Promoção ou variante inexistente | 404 (`NotFoundException`) |
| Sem autenticação no admin | 401 |
| Usuário autenticado sem perfil ADMIN | 403 |

## Regras do Serviço

- `generateUniqueSlug`: `SlugUtil.slugify(name)`, fallback `promocao`, sufixo `-2`, `-3` para colisões.
- `rename`: preserva `slug` e `position`.
- `delete`: remove a promoção e renumera as restantes; a lista de itens vai por cascata.
- `reorder`: deduplica ids, rejeita ids desconhecidos **antes** de gravar e mantém no fim as
  promoções não informadas.
- `replaceItems`: valida todas as variantes **antes** de apagar a seleção anterior (404 atômico),
  deduplica e renumera posições. A remoção usa `DELETE` em lote (`@Modifying`, `flushAutomatically`,
  `clearAutomatically`) para executar no banco antes dos inserts — uma exclusão derivada do Spring Data
  só marca entidades para remoção e o Hibernate grava os inserts primeiro, gerando 409 na chave única.
- `listPromotions(false)` descarta promoções sem itens ativos; `listPromotions(true)` mantém tudo.

## Garantia de Qualidade

`PromotionServiceDDTTest` cobre 18 cenários P01–P18: visibilidade na vitrine/painel, ordem,
slug único com sufixo, renomeação preservando slug, exclusão fechando posições, reordenação válida/
com duplicatas/com id inválido, substituição de itens com dedupe/lista vazia/404 atômico e busca por
slug (inclusive promoção vazia → 404).

`PromotionControllerIntegrationTest` cobre 13 cenários CF01–CF13: contrato público e admin, 401,
403 CUSTOMER, validação 422, criação, renomeação, exclusão, reordenação, itens e candidatas.

`PromotionItemReplacementRepositoryTest` (P01–P04) usa `@DataJpaTest` com a chave única declarada
também na entidade JPA e cobre adicionar 2ª/3ª variante, trocar variante e esvaziar a seleção sem
violar `uq_promotion_item_variant`.

## Variáveis de Ambiente

Nenhuma variável específica desta feature. A migration usa o mesmo `datasource` do projeto.

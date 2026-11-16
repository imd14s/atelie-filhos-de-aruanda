# Backend — Home Highlights (Destaques da Home)

## Objetivo Técnico

API que persiste e expõe os destaques do carrossel "Destaques do Ateliê" da vitrine. O destaque é
aplicado por **variante** de produto e possui **ordem de exibição**, sem limite de quantidade.

## Localização

| Camada | Arquivo |
|--------|---------|
| Migration | `backend/src/main/resources/db/migration/V11__create_home_highlights.sql` |
| Domain (modelo) | `backend/src/main/java/com/atelie/ecommerce/domain/catalog/model/HomeHighlight.java` |
| Domain (port) | `backend/src/main/java/com/atelie/ecommerce/domain/catalog/repository/HomeHighlightRepository.java` |
| Domain (port variante) | `backend/src/main/java/com/atelie/ecommerce/domain/catalog/gateway/ProductVariantGateway.java` |
| Infrastructure | `backend/src/main/java/com/atelie/ecommerce/infrastructure/persistence/home/` (entity, repositório JPA, adapter) |
| Application (service) | `backend/src/main/java/com/atelie/ecommerce/application/service/catalog/home/HomeHighlightService.java` |
| Application (DTOs) | `backend/src/main/java/com/atelie/ecommerce/application/dto/catalog/home/` |
| API (público) | `backend/src/main/java/com/atelie/ecommerce/api/catalog/home/HomeHighlightController.java` |
| API (admin) | `backend/src/main/java/com/atelie/ecommerce/api/admin/AdminHomeHighlightController.java` |

## Tecnologias e Bibliotecas

- Java 21, Spring Boot 3.2.1, Spring Data JPA, Flyway, MapStruct (não usado neste recorte), JUnit 5
  + Mockito, ArchUnit (proteção de camadas)

## Contrato de Interface (API)

| Método | Rota | Acesso | Descrição |
|--------|------|--------|-----------|
| GET | `/api/home/highlights` | público | Lista ordenada (somente variantes ativas) |
| GET | `/api/admin/home-highlights` | ADMIN | Lista ordenada (inclui variantes inativas) |
| PUT | `/api/admin/home-highlights` | ADMIN | Substitui a lista completa (`{ variantIds: [...] }`) |
| GET | `/api/admin/home-highlights/candidates?q=&page=&size=` | ADMIN | Variantes ativas paginadas |

### Respostas esperadas

| Situação | Status | Payload |
|----------|--------|---------|
| Listagem pública/admin | 200 | `HomeHighlightResponse[]` |
| Gravação válida | 200 | `HomeHighlightResponse[]` (lista persistida) |
| Variante inexistente | 404 | `ErrorResponse` (`NotFoundException`) |
| Sem autenticação (admin) | 401 | `ErrorResponse` |
| `ROLE_CUSTOMER` (admin) | 403 | `ErrorResponse` |
| Corpo inválido | 400 | `ErrorResponse` com mapa de erros |

## Regras de Negócio (HomeHighlightService)

1. `listHighlights(includeInactive)` — ordena por `position`; variantes inativas são omitidas quando
   `includeInactive = false` (vitrine).
2. `replaceHighlights(variantIds)` — valida a existência de **todas** as variantes (404 antes de
   gravar), **deduplica** preservando a primeira ocorrência, regrava as posições `0..n-1` e persiste.
3. Operação **idempotente**.

## Modelo de Dados

```sql
CREATE TABLE IF NOT EXISTS public.home_highlights (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    variant_id UUID NOT NULL REFERENCES public.product_variants(id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_home_highlights_variant UNIQUE (variant_id)
);
CREATE INDEX IF NOT EXISTS idx_home_highlights_position ON public.home_highlights (position);
```

## Garantia de Qualidade

| Teste | Cobertura |
|-------|-----------|
| `HomeHighlightServiceDDTTest` | 12 cenários DDT (ordenação, filtro de inativas, dedupe, 404, idempotência, dados expostos) |
| `HomeHighlightControllerIntegrationTest` | 6 cenários (público 200, admin 200, 401, 403, PUT com ordem, 400) |
| `ProductVariantSearchIntegrationDDTTest` | 5 cenários de busca de variante contra o banco real |

## Observações Importantes

- **Fix aplicado** em `ProductVariantSpecification`: a busca textual usava `root.get("name")`, mas a
  entidade `ProductVariantEntity` **não possui** o atributo `name` (tem `title`) → qualquer busca por
  `q` em variantes estourava `IllegalArgumentException` em runtime. Corrigido para `title` e
  acrescida a busca por **SKU**.
- `JpaProductVariantRepository.findAllByIdIn` usa `@EntityGraph({"media", "product"})` para evitar
  `LazyInitializationException` na leitura dos destaques fora da transação.

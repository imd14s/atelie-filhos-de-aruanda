# Backend - Outdoor da Loja

## Objetivo Técnico

Persistir os banners promocionais do outdoor, validar o destino do clique, resolver a URL pública e
oferecer APIs separadas para vitrine e administração, respeitando Clean Architecture.

## Localização

| Camada | Caminho |
|--------|---------|
| Migration | `src/main/resources/db/migration/V14__create_outdoor_banners.sql` |
| Domínio | `src/main/java/com/atelie/ecommerce/domain/outdoor/` |
| Aplicação | `src/main/java/com/atelie/ecommerce/application/service/outdoor/OutdoorBannerService.java` |
| DTOs | `src/main/java/com/atelie/ecommerce/application/dto/outdoor/` |
| API pública | `src/main/java/com/atelie/ecommerce/api/outdoor/OutdoorBannerController.java` |
| API admin | `src/main/java/com/atelie/ecommerce/api/admin/AdminOutdoorBannerController.java` |
| Infraestrutura | `src/main/java/com/atelie/ecommerce/infrastructure/persistence/outdoor/` |
| Testes | `src/test/java/com/atelie/ecommerce/{application/service/outdoor,api/outdoor}/` |

## Tecnologias

Spring Boot, Spring Data JPA, Flyway, Lombok, Bean Validation, Spring Security (`@PreAuthorize`),
JUnit 5, Mockito e MockMvc.

## Contrato de API

| Método | Rota | Descrição |
|--------|------|-----------|
| GET | `/api/home/outdoor` | Lista visível na vitrine (público) |
| GET | `/api/admin/outdoor/banners` | Lista completa para o painel |
| GET | `/api/admin/outdoor/banners/candidates` | Busca paginada de variantes (`q`, `page`, `size`) |
| POST | `/api/admin/outdoor/banners` | Cria banner → 201 |
| PUT | `/api/admin/outdoor/banners/{id}` | Edita banner → 200 |
| DELETE | `/api/admin/outdoor/banners/{id}` | Exclui banner → 204 |
| PATCH | `/api/admin/outdoor/banners/reorder` | Reordena banners → 200 |

### Segurança

`GET /api/home/**` é `permitAll` no `SecurityConfig`; as rotas `/api/admin/**` exigem
`ROLE_ADMIN` ou `ROLE_EMPLOYEE`, com `@PreAuthorize("hasRole('ADMIN')")` no controller.
Nenhuma entidade JPA é exposta: controllers recebem/devolvem apenas DTOs de `application.dto`.

## Regras de Aplicação

- `create`: posição = quantidade atual; valida variante existente ou URL iniciando com `/`, `http://` ou `https://`.
- `update`: preserva posição e valida o destino novamente.
- `delete`: exclui e renumera as posições remanescentes.
- `reorder`: deduplica ids, rejeita ids desconhecidos com `NotFoundException` e grava posições 0..n-1.
- `listForStore`: ignora banners com variante inativa/removida; `listForAdmin` mantém todos.
- URL externa (http/https) é sinalizada em `externalLink` para abrir em nova aba na loja.

## Modelo de Dados

Ver `docs/MAP_SCHEMA.md` e `docs/spec/outdoor.md`. `variant_id` usa `ON DELETE SET NULL`
(programador de banner inválido continua editável no painel).

## Garantia de Qualidade

- `OutdoorBannerServiceDDTTest`: matriz de 7 cenários de vitrine, 4 de validação de destino,
  edição/exclusão inexistente, dedupe de ordem e texto alternativo.
- `OutdoorBannerControllerIntegrationTest`: vitrine pública sem auth, 401/403 no painel, CRUD,
  validação 422 e reordenação.

Comando: `mvn -o -Dtest=OutdoorBannerServiceDDTTest,OutdoorBannerControllerIntegrationTest test`.

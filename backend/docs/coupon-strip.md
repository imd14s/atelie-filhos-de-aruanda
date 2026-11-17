# Backend — Faixa de Cupom da Loja + Limite Total Ilimitado

## Objetivo Técnico

API que persiste e expõe a **faixa de cupom** exibida no topo da vitrine. A faixa é uma
**configuração única** (singleton) com dois estados: ligada/desligada e o **cupom selecionado**
(no máximo 1). Também fecha a lacuna do **cupom sem limite total de usos** (`usage_limit` nulo) e
rejeita `maxUsage = 0`, que antes deixava o cupom sempre inválido.

## Localização

| Camada | Arquivo |
|--------|---------|
| Migration | `backend/src/main/resources/db/migration/V12__create_coupon_strip.sql` |
| Domain (modelo) | `backend/src/main/java/com/atelie/ecommerce/domain/marketing/model/CouponStrip.java` |
| Domain (port) | `backend/src/main/java/com/atelie/ecommerce/domain/marketing/gateway/CouponStripGateway.java` |
| Infrastructure (entity) | `backend/src/main/java/com/atelie/ecommerce/infrastructure/persistence/marketing/CouponStripEntity.java` |
| Infrastructure (repositório) | `backend/src/main/java/com/atelie/ecommerce/infrastructure/persistence/marketing/JpaCouponStripRepository.java` |
| Infrastructure (adapter) | `backend/src/main/java/com/atelie/ecommerce/infrastructure/persistence/marketing/CouponStripPersistenceGateway.java` |
| Application (service) | `backend/src/main/java/com/atelie/ecommerce/application/service/marketing/CouponStripService.java` |
| Application (DTOs) | `backend/src/main/java/com/atelie/ecommerce/application/dto/marketing/CouponStripResponse.java`, `CouponStripCouponResponse.java`, `UpdateCouponStripRequest.java` |
| API (mapper) | `backend/src/main/java/com/atelie/ecommerce/api/marketing/mapper/CouponStripMapper.java` |
| API (público) | `backend/src/main/java/com/atelie/ecommerce/api/marketing/CouponStripController.java` |
| API (admin) | `backend/src/main/java/com/atelie/ecommerce/api/admin/AdminCouponStripController.java` |
| Segurança | `backend/src/main/java/com/atelie/ecommerce/infrastructure/config/security/SecurityConfig.java` |
| Validação do cupom | `backend/src/main/java/com/atelie/ecommerce/application/dto/marketing/CouponRequestDTO.java` |

## Tecnologias e Bibliotecas

- Java 21, Spring Boot 3.2.1, Spring Data JPA, Flyway, JUnit 5 + Mockito, ArchUnit
  (`MarketingArchitectureDDTTest`)

## Contrato de Interface (API)

| Método | Rota | Acesso | Descrição |
|--------|------|--------|-----------|
| GET | `/api/catalog/coupons/strip` | público | `{ enabled, coupon }` — `coupon` nulo quando desligada/sem seleção |
| GET | `/api/admin/marketing/coupon-strip` | ADMIN | Estado da faixa para o painel |
| PUT | `/api/admin/marketing/coupon-strip` | ADMIN | Grava `{ enabled, couponId }` |

### Regras de segurança

- O endpoint público `GET /api/catalog/coupons/strip` precisa de `permitAll` **antes** de
  `/api/catalog/coupons/**` (que exige autenticação) — **a primeira regra que casa vence** no
  Spring Security.
- O painel usa `@PreAuthorize("hasRole('ADMIN')")` **e** a regra de `SecurityConfig`.

### Exemplo de Request (PUT)

```json
{ "enabled": true, "couponId": "74da500f-d45f-4df6-b66f-3080394cf92b" }
```

### Respostas esperadas

| Situação | Status | Payload |
|----------|--------|---------|
| Leitura pública/admin | 200 | `CouponStripResponse` |
| Gravação válida | 200 | `CouponStripResponse` (estado persistido) |
| Cupom inexistente | 404 | `ErrorResponse` (`NotFoundException`) |
| Sem autenticação (admin) | 401 | `ErrorResponse` |
| `ROLE_CUSTOMER` (admin) | 403 | `ErrorResponse` |
| `enabled` nulo | 422 | `ErrorResponse` com mapa de erros |

> **Lição (`docs/MEMORIA.md`):** validação de bean neste projeto responde **422**
> (`GlobalExceptionHandler` → `UNPROCESSABLE_ENTITY`), não 400.

## Modelo de Dados

Tabela `coupon_strip` (migration `V12__create_coupon_strip.sql`): singleton com `enabled` e
`coupon_id` (FK `coupons(id)` ON DELETE SET NULL). O `UPDATE`/`DELETE` é feito como em
`abandoned_cart_configs` (`deleteAll()` + `save()`), garantindo **uma única linha**.

## Limite total ilimitado (coupons)

Nenhuma coluna nova: "ilimitado" é `usage_limit` **nulo** — comportamento já suportado em
`CouponService.validateRegularCoupon` (passo 2), `isStillRedeemableBy` e `getPublicCoupons`. O que
muda:

- `CouponRequestDTO.maxUsage` ganha `@Min(1)` → `0` e negativos são **422** (antes, `0` deixava o
  cupom sempre inválido, pois `usedCount(0) >= usageLimit(0)`).
- `maxUsage` nulo continua aceito e é gravado como `usage_limit = null`.

## Garantia de Qualidade

| Arquivo | Cenários |
|---------|----------|
| `CouponStripServiceDDTTest.java` | Estado padrão, cupom exposto só quando ligada, 404, limpeza ao desligar, idempotência, fronteiras |
| `CouponStripControllerIntegrationTest.java` | Público/admin 200, 401, 403, PUT com cupom, 404, 422 |
| `CouponUnlimitedLimitDDTTest.java` | Ilimitado segue válido, limite definido bloqueia, create/update preservam nulo |
| `AdminCouponUnlimitedIntegrationTest.java` | `maxUsage` nulo cria ilimitado, `0`/negativo 422, listagem com limite vazio |

## Regras de Negócio

1. Faixa é **singleton**; no máximo 1 cupom selecionado.
2. **Desligar limpa a seleção**; `couponId` nulo também limpa.
3. Cupom inexistente → 404 e nada é gravado.
4. `enabled` obrigatório (`@NotNull`).
5. `usageLimit == null` = ilimitado; `maxUsage` menor que 1 → 422.

## Variáveis de Ambiente

Nenhuma nova. Usa o PostgreSQL já configurado no projeto.

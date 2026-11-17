# 🎟️ Faixa de Cupom da Loja + Limite Total Ilimitado - Visão Global

## Visão Geral e Objetivo de Negócio

A **faixa de cupom** é a faixa animada exibida no topo de **todas** as páginas da loja. Até aqui ela
**escolhia sozinha** o "melhor cupom público" (o de maior desconto percentual), sem qualquer
intervenção do administrador: o admin não controlava **qual** cupom aparecia nem **se** a faixa
aparecia.

Além disso, o formulário de cupom **não tinha** a opção de cupom **sem limite total de usos** — o
campo "Limite Total" era obrigatório e um valor `0` (campo apagado) deixava o cupom **sempre inválido**
(`usedCount(0) >= usageLimit(0)`).

### Problemas Resolvidos

- Faixa de cupom **sem curadoria** — o admin não escolhia o cupom da vitrine
- Ausência de **controle de exibição** (não havia como esconder a faixa em campanhas sazonais)
- Cupom **sem limite total de usos** — impossível divulgar uma promoção sem data de fim de uso
- Bug latente: `usage_limit = 0` deixava o cupom **permanentemente inválido** (não "ilimitado")
- Faixa exibindo **"10%"** para cupom de **valor fixo** (texto do marquee fixo em percentual)

### Objetivos

1. **Ligar/desligar** a faixa de cupom da loja a partir do painel
2. **Escolher** exatamente **1 cupom** para a faixa (clique no "+" ou arrastar-e-soltar)
3. **Remover** o cupom da faixa (lixeira ou arrastar de volta para a listagem)
4. Exibir a faixa na loja **apenas** quando houver cupom selecionado
5. Permitir **cupom ilimitado** (sem limite total de usos) no formulário de cupom
6. Manter o **Limite por Usuário** inalterado (sempre editável pelo admin)

## Arquitetura / Fluxo

```mermaid
sequenceDiagram
    participant A as Admin (Dashboard)
    participant B as Backend API
    participant DB as Banco de Dados
    participant S as Store (Vitrine)

    Note over A,B: Fluxo 1: Curadoria da faixa
    A->>B: GET /api/admin/marketing/coupon-strip
    B->>DB: Lê a configuração única (coupon_strip)
    B-->>A: { enabled, coupon }

    A->>B: PUT /api/admin/marketing/coupon-strip { enabled: true, couponId }
    B->>DB: Valida o cupom + regrava a linha única
    B-->>A: { enabled, coupon }

    Note over S,B: Fluxo 2: Vitrine
    S->>B: GET /api/catalog/coupons/strip
    B->>DB: Lê a configuração + o cupom selecionado
    B-->>S: { enabled, coupon }
    S->>S: Faixa animada com o código do cupom escolhido
```

## Projetos Envolvidos no Monorepo

| Projeto | Responsabilidade |
|---------|------------------|
| `backend/` | Persistência da configuração única da faixa, validação do cupom selecionado e APIs (pública e admin) |
| `dashboard/` | Tela de cupons: toggle da faixa, espaço de seleção (lista) com "+"/lixeira e drag & drop; toggle "Ilimitado" no formulário |
| `store/` | Vitrine: a faixa animada passa a exibir o cupom curado pelo admin |

## Modelo de Dados

Tabela dedicada `coupon_strip` (migration `V12__create_coupon_strip.sql`):

| Coluna | Tipo | Restrição | Descrição |
|--------|------|-----------|-----------|
| `id` | `uuid` | PK, default `gen_random_uuid()` | Identificador da configuração |
| `enabled` | `boolean` | NOT NULL, default `false` | Faixa ligada? |
| `coupon_id` | `uuid` | FK → `coupons(id)` ON DELETE SET NULL | Cupom exibido na faixa |
| `created_at` | `timestamptz` | NOT NULL, default `now()` | Data de criação |
| `updated_at` | `timestamptz` | NOT NULL, default `now()` | Data da última alteração |

**Decisões de modelagem (lições de `docs/MEMORIA.md`):**
- **Tabela dedicada** em vez de coluna em `coupons`: o toggle e a seleção precisam ser gravados
  **na mesma transação** (uma única fonte de verdade). Dividir entre `coupons` e `system_config`
  criaria estado inconsistente (faixa ligada sem cupom, cupom marcado com a faixa desligada).
- **Singleton** com a mesma mecânica já usada em `abandoned_cart_configs` (`findFirst()` +
  `deleteAll()` + `save()`): a faixa é uma configuração única.
- `ON DELETE SET NULL`: excluir o cupom **limpa a seleção** sem quebrar a faixa.
- **Sem** índice único parcial sobre flag mutável (quebraria swap dentro de um flush do Hibernate).
- `IF NOT EXISTS`: o perfil `dev` usa `ddl-auto: update` (Hibernate pode criar a tabela antes).

**Limite total do cupom** — nenhuma coluna nova: "ilimitado" é o `usage_limit` **nulo**, valor que o
backend **já** tratava como ausência de limite (`CouponService.validateRegularCoupon` passo 2,
`isStillRedeemableBy`, `getPublicCoupons`). O que faltava era:
- o `@Min(1)` em `maxUsage` (fecha o bug de `maxUsage = 0`, que deixava o cupom sempre inválido);
- o toggle "Ilimitado" no formulário (envia `maxUsage: null`).

## APIs REST

| Método | Rota | Acesso | Descrição |
|--------|------|--------|-----------|
| GET | `/api/catalog/coupons/strip` | público | `{ enabled, coupon }` — `coupon` nulo quando desligada ou sem seleção |
| GET | `/api/admin/marketing/coupon-strip` | ADMIN | Estado da faixa usado pelo painel |
| PUT | `/api/admin/marketing/coupon-strip` | ADMIN | Grava `{ enabled, couponId }` (`couponId: null` limpa a seleção) |

### Corpo da requisição de atualização

```json
{ "enabled": true, "couponId": "74da500f-d45f-4df6-b66f-3080394cf92b" }
```

### Resposta

```json
{
  "enabled": true,
  "coupon": {
    "id": "74da500f-d45f-4df6-b66f-3080394cf92b",
    "code": "VERAS25",
    "discountType": "PERCENTAGE",
    "discountValue": 25,
    "minPurchaseValue": 100,
    "expiresAt": "2026-12-31T23:59:59"
  }
}
```

## Regras de Negócio

1. **No máximo 1 cupom** na faixa — adicionar outro **substitui** o anterior.
2. **Desligar a faixa limpa a seleção** do cupom (estado previsível: faixa desligada = faixa vazia).
3. Cupom inexistente na requisição → **404** e **nada é gravado** (a faixa anterior é preservada).
4. O endpoint público **nunca** expõe o cupom quando a faixa está desligada ou sem seleção.
5. Excluir o cupom selecionado → a faixa fica **sem cupom** (`ON DELETE SET NULL`).
6. A gravação é **idempotente**: gravar o mesmo estado duas vezes produz o mesmo resultado.
7. `enabled` é **obrigatório** na requisição (`@NotNull`) — falha de validação responde **422**.
8. **Cupom ilimitado** (`maxUsage: null`) nunca é bloqueado por limite global de usos.
9. `maxUsage` com valor **menor que 1** é **rejeitado** (422) — `0` não significa "ilimitado".
10. O **Limite por Usuário** (`usageLimitPerUser`) **não muda**: continua editável e sempre aplicado.

## Dependências Externas Compartilhadas

Nenhuma. A funcionalidade usa apenas o PostgreSQL do projeto e as APIs internas da loja/dashboard.

## Segurança

| Item | Regra |
|------|-------|
| Vitrine (`/api/catalog/coupons/strip`) | Pública (somente leitura de dados públicos de promoção) |
| Painel (`/api/admin/marketing/coupon-strip/**`) | `ROLE_ADMIN` (`@PreAuthorize` + `SecurityConfig`) |
| IDOR | O painel exige role administrativa; a vitrine não aceita ids do usuário, apenas a faixa curada |
| Validação de entrada | `@NotNull` em `enabled`; cupom validado contra o catálogo antes de gravar |
| Mínima exposição | A vitrine recebe apenas código, tipo/valor do desconto e valor mínimo — nada de contadores de uso ou dados do dono |

> **Nota de segurança (`SecurityConfig`):** a rota pública precisa de uma regra **antes** de
> `/api/catalog/coupons/**` (que exige autenticação) — no Spring Security **a primeira regra que
> casa vence**.

## Testes

| Camada | Arquivo | Cobertura |
|--------|---------|-----------|
| Unit (DDT) | `backend/src/test/java/.../CouponStripServiceDDTTest.java` | 12 cenários: faixa padrão, cupom exposto apenas quando ligado, 404 de cupom inexistente, limpeza ao desligar, estados de fronteira |
| Integração (API) | `backend/src/test/java/.../CouponStripControllerIntegrationTest.java` | 10 cenários: público 200 (ligada/desligada), admin 200, 401 sem auth, 403 para cliente, PUT com cupom, PUT com cupom inexistente (404), payload inválido (422) |
| Unit (DDT) | `backend/src/test/java/.../CouponUnlimitedLimitDDTTest.java` | 4 cenários: cupom ilimitado segue válido, limite definido continua bloqueando, create/update preservam o limite nulo |
| Integração (API) | `backend/src/test/java/.../AdminCouponUnlimitedIntegrationTest.java` | 4 cenários: `maxUsage` nulo cria cupom ilimitado, `0` e negativo rejeitados (422), listagem devolve limite vazio |
| Unit (Dashboard) | `dashboard/src/pages/marketing/CouponList.test.tsx` | 8 cenários: espaço da faixa oculto/visível, toggle, "+", lixeira, drag & drop (adicionar/remover), coluna "ilimitado" |
| Unit (Dashboard) | `dashboard/src/pages/marketing/CouponModalUnlimited.test.tsx` | 8 cenários: toggle nasce desligado, some/volta o campo, payload `maxUsage` nulo/preenchido, edição de cupom ilimitado, limite por usuário intacto |
| Unit (Store) | `store/src/components/PublicCouponBanner.test.tsx` | 5 cenários: faixa desligada, faixa sem cupom, cupom exibido, valor fixo em R$, valor mínimo de compra |

## Fichas Técnicas

- Dashboard: `dashboard/docs/coupon-strip.md`
- Store: `store/docs/coupon-strip.md`
- Backend: `backend/docs/coupon-strip.md`

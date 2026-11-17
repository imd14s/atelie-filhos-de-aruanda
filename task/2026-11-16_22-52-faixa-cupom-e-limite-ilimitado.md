# Faixa de Cupom da Loja + Limite Total "Ilimitado"

**Data de Criação:** 2026-11-16 22:52
**Agente:** OpenCode (minimax-m3.1-flash-free)
**Branch:** `feat/coupon-strip` (a partir da `dev`)
**Status:** ✅ IMPLEMENTADO — backend, dashboard, store, testes e documentação concluídos

---

## Objetivo (linguagem de negócio)

### Parte 1 — "Faixa de cupom" da loja

Hoje a loja tem uma **faixa animada no topo de todas as páginas** que anuncia um cupom. Essa faixa
**escolhe sozinha** o "melhor cupom público" (o de maior desconto percentual) — o administrador não
controla **qual** cupom aparece nem **se** a faixa aparece.

A nova tela de cupons do painel ganha:

- um **botão de liga/desliga da faixa** na mesma linha do botão "+ Criar Cupom" (toggle **antes** do
  botão, conforme pedido);
- quando a faixa está **ligada**, aparece um **espaço da faixa de cupom** (em formato de lista) na
  tela de cupons, que aceita **apenas 1 cupom**;
- o cupom entra no espaço **clicando no ícone "+"** da linha do cupom (na coluna de ação, exibido
  **somente quando o toggle está ligado**) **ou arrastando** a linha do cupom para o espaço;
- o cupom sai do espaço **clicando na lixeira** (na coluna de ação da linha da faixa) **ou arrastando**
  a linha da faixa de volta para a tabela;
- a **faixa só é exibida na loja** quando o toggle está ligado **e** há um cupom no espaço.

### Parte 2 — Limite total de uso "Ilimitado"

No formulário de criação/edição de cupom, o campo **"Limite Total"** passa a ter um **toggle
"Ilimitado"** logo abaixo do rótulo:

- **ligado** → o campo de número some e o cupom passa a **não ter limite de usos** (o campo não é
  aceito no formulário);
- **desligado** → o campo de número aparece e o administrador define o limite geral de usos;
- o **"Limite por Usuário"** **não muda** (continua sendo sempre editável pelo administrador).

---

## Hierarquia de Verdade

Banco de Dados → Testes Backend → Backend → Testes Frontend → Frontend

---

## Decisões de Modelagem (lidas da memória do projeto)

| Decisão | Justificativa |
|---|---|
| **Tabela dedicada `coupon_strip`** (singleton) em vez de coluna em `coupons` | `docs/MEMORIA.md` (Destaques da Home): *"curadoria de vitrine é um recurso de dados, não de layout"*. A faixa tem **duas** partes (toggle + cupom escolhido) que precisam ser gravadas **atomicamente** — divididas entre `coupons` e `system_config` criariam duas fontes de verdade e estado inconsistente. |
| **Mecânica singleton** (`findFirst()` + `deleteAll()` + `save()`) | Idêntica ao módulo já existente `abandoned_cart_configs` (`enabled` + `coupon_id` com `ON DELETE SET NULL`). Sem tabela duplicada, sem índice único parcial sobre flag mutável. |
| **"Ilimitado" = `usage_limit NULL`** | O backend **já** trata `usageLimit == null` como ilimitado (`CouponService.validateRegularCoupon` passo 2, `isStillRedeemableBy`, `getPublicCoupons`). `CouponService.create/update` **não** coercem `null` para `0`. Logo, o toggle é **puramente de front** + uma validação `@Min(1)` para fechar o bug latente de `maxUsage = 0` (que hoje deixa o cupom **sempre inválido**). |
| **`is_public` continua intacto** | `is_public` controla a visibilidade do cupom na lista "meus cupons" (`GET /api/catalog/coupons/me`). É uma regra **diferente** da faixa — não pode ser reutilizada. |
| **`getBestPublicCoupon` (loja) sai de cena** | A escolha automática conflitaria com a curadoria do admin (a loja passaria a exibir um cupom que ele não escolheu). A faixa passa a ser 100% curada. |

---

## Arquivos a Criar/Modificar

### Backend — infraestrutura
| Arquivo | Ação |
|---|---|
| `backend/src/main/resources/db/migration/V12__create_coupon_strip.sql` | **novo** — tabela `coupon_strip` (singleton) |
| `backend/src/main/java/com/atelie/ecommerce/infrastructure/persistence/marketing/entity/CouponStripEntity.java` | **novo** |
| `backend/src/main/java/com/atelie/ecommerce/infrastructure/persistence/marketing/JpaCouponStripRepository.java` | **novo** |
| `backend/src/main/java/com/atelie/ecommerce/infrastructure/persistence/marketing/CouponStripPersistenceGateway.java` | **novo** (implementa a porta) |

### Backend — domain
| Arquivo | Ação |
|---|---|
| `backend/src/main/java/com/atelie/ecommerce/domain/marketing/model/CouponStrip.java` | **novo** |
| `backend/src/main/java/com/atelie/ecommerce/domain/marketing/gateway/CouponStripGateway.java` | **novo** (port) |

### Backend — application
| Arquivo | Ação |
|---|---|
| `backend/src/main/java/com/atelie/ecommerce/application/service/marketing/CouponStripService.java` | **novo** |
| `backend/src/main/java/com/atelie/ecommerce/application/dto/marketing/CouponStripResponse.java` | **novo** |
| `backend/src/main/java/com/atelie/ecommerce/application/dto/marketing/CouponStripCouponResponse.java` | **novo** |
| `backend/src/main/java/com/atelie/ecommerce/application/dto/marketing/UpdateCouponStripRequest.java` | **novo** |
| `backend/src/main/java/com/atelie/ecommerce/application/dto/marketing/CouponRequestDTO.java` | **modificado** — `@Min(1)` em `maxUsage` |

### Backend — api
| Arquivo | Ação |
|---|---|
| `backend/src/main/java/com/atelie/ecommerce/api/marketing/CouponStripController.java` | **novo** (público) |
| `backend/src/main/java/com/atelie/ecommerce/api/admin/AdminCouponStripController.java` | **novo** (ADMIN) |
| `backend/src/main/java/com/atelie/ecommerce/infrastructure/config/security/SecurityConfig.java` | **modificado** — `GET /api/catalog/coupons/strip` → `permitAll` |

### Dashboard
| Arquivo | Ação |
|---|---|
| `dashboard/src/pages/marketing/CouponList.tsx` | **modificado** — toggle + espaço da faixa + coluna de ação com "+" |
| `dashboard/src/pages/marketing/CouponStripSection.tsx` | **novo** — área da faixa (lista, drop target) |
| `dashboard/src/pages/marketing/CouponModal.tsx` | **modificado** — toggle "Ilimitado" no Limite Total |
| `dashboard/src/services/MarketingService.ts` | **modificado** — `getCouponStrip()` / `updateCouponStrip()` |
| `dashboard/src/types/marketing.ts` | **modificado** — `usageLimit: number \| null`, `maxUsage?: number \| null`, tipos da faixa |

### Store
| Arquivo | Ação |
|---|---|
| `store/src/services/marketingService.ts` | **modificado** — `getCouponStrip()`; removal de `getBestPublicCoupon` |
| `store/src/components/PublicCouponBanner.tsx` | **modificado** — consome a faixa curada; trata cupom de percentual e valor fixo |
| `store/src/types/marketing.ts` | **modificado** — tipo `CouponStrip` |

### Testes (novos)
| Arquivo | Camada |
|---|---|
| `backend/src/test/java/.../marketing/CouponStripServiceDDTTest.java` | Unit DDT (service) |
| `backend/src/test/java/.../marketing/CouponStripControllerIntegrationTest.java` | Integração API (RBAC 401/403/200 + público) |
| `backend/src/test/java/.../admin/AdminCouponUnlimitedIntegrationTest.java` | Integração API (maxUsage null / 0) |
| `backend/src/test/java/.../marketing/CouponUnlimitedLimitDDTTest.java` | Unit DDT (validação sem limite) |
| `dashboard/src/pages/marketing/CouponList.test.tsx` | Unit (toggle, "+", lixeira, drag & drop) |
| `dashboard/src/pages/marketing/CouponModalUnlimited.test.tsx` | Unit (toggle Ilimitado) |
| `store/src/components/PublicCouponBanner.test.tsx` | Unit (exibe/oculta a faixa) |

### Documentação
`docs/spec/coupon-strip.md` (novo) · `docs/MAP_SCHEMA.md` · `docs/MASTER_INDEX.md` ·
`docs/MEMORIA.md` · `dashboard/docs/coupon-strip.md` (novo) · `store/docs/coupon-strip.md` (novo)

---

## Especificação Técnica

### 1. Banco de dados — `V12__create_coupon_strip.sql`

```sql
CREATE TABLE IF NOT EXISTS public.coupon_strip (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    enabled BOOLEAN NOT NULL DEFAULT false,
    coupon_id UUID REFERENCES public.coupons(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

- `ON DELETE SET NULL`: excluir o cupom **limpa a seleção** da faixa (o toggle continua gravado).
- **Sem** `UNIQUE` no `coupon_id`: o singleton é garantido pela camada de aplicação (1 linha).
- `IF NOT EXISTS`: o perfil `dev` usa `ddl-auto: update` (Hibernate pode criar a tabela antes).

### 2. Backend — endpoints

| Método | Rota | Regra | Descrição |
|---|---|---|---|
| GET | `/api/catalog/coupons/strip` | público | `{ enabled, coupon }` — `coupon` = `null` se desativado/sem seleção |
| GET | `/api/admin/marketing/coupon-strip` | ADMIN | Estado do painel (toggle + cupom completo) |
| PUT | `/api/admin/marketing/coupon-strip` | ADMIN | Grava `{ enabled, couponId }` — `couponId: null` limpa a seleção |

**Regras de negócio (`CouponStripService`)**

- `getStrip()`: lê a linha singleton; se não existir, devolve o estado padrão `{ enabled: false, coupon: null }`.
- `getPublicStrip()`: devolve `coupon = null` quando `enabled == false` **ou** não há cupom selecionado;
  quando há, devolve apenas os dados de exibição (código, tipo/valor do desconto, valor mínimo).
- `updateStrip(enabled, couponId)`:
  - `couponId != null` → valida que o cupom **existe** (404 `NotFoundException` caso contrário);
  - grava `enabled` + `couponId` em **uma** linha (deleteAll + save, padrão `abandoned_cart_configs`);
  - `couponId == null` → limpa a seleção.
- O endpoint público **nunca** expõe dados sensíveis (só código, desconto e valor mínimo).

**DTOs**

- `CouponStripCouponResponse`: `id`, `code`, `discountType`, `discountValue`, `minPurchaseValue`, `expiresAt`.
- `CouponStripResponse`: `enabled` (boolean), `coupon` (`CouponStripCouponResponse` ou `null`).
- `UpdateCouponStripRequest`: `enabled` (`@NotNull`), `couponId` (`UUID`, opcional).

**SecurityConfig** — inserir **antes** da regra `/api/catalog/coupons/**` (a primeira regra que casa vence):
```java
.requestMatchers(HttpMethod.GET, "/api/catalog/coupons/strip").permitAll()
```

**`CouponRequestDTO.maxUsage`** — `@Min(value = 1, message = "O limite total deve ser maior que zero")`.
`null` (ilimitado) continua válido; `0` passa a ser **rejeitado** (bug latente: hoje `0` deixa o cupom
sempre inválido, pois `usedCount(0) >= usageLimit(0)`).

### 3. Dashboard — tela de cupons

**Cabeçalho**: `h1` + subtítulo à esquerda; à direita, **toggle "Faixa de cupom"** e **botão
"+ Criar Cupom"** na **mesma linha** (toggle **antes** do botão).

**Espaço da faixa** (visível **somente** quando o toggle está ligado), acima da tabela de cupons:
- título "Faixa de cupom da loja" + contador;
- **lista** (não cards) com **1 linha**: código, desconto, usos, validade + **lixeira** na coluna de ação;
- estado vazio: "Nenhum cupom na faixa. Use o botão + para escolher um cupom.";
- é **drop target**: arrastar uma linha da tabela para cá adiciona o cupom.

**Tabela de cupons**:
- coluna de ação ganha o **ícone "+"** — exibido **somente** quando o toggle está ligado;
- arrastar uma linha da tabela para a área da faixa adiciona o cupom;
- arrastar a linha da faixa de volta para a tabela **remove** o cupom da faixa.

**Persistência**: cada ação (ligar/desligar, adicionar, remover) chama
`PUT /api/admin/marketing/coupon-strip` com `{ enabled, couponId }` — update otimista + `addToast`
(sucesso/erro); em erro, recarrega o estado do servidor.

**Modal de cupom — "Ilimitado"**:
- toggle abaixo do rótulo "Limite Total", com o texto "Ilimitado";
- **ligado** → o input de número é **removido** do DOM e o payload envia `maxUsage: null`;
- **desligado** → o input aparece (mínimo 1) e o payload envia o número;
- ao **editar** um cupom já ilimitado (`usageLimit === null` na resposta), o toggle abre **ligado**;
- o campo "Limite por Usuário" **permanece intocado** (mesmo comportamento, mesmos campos).

**Tipos (`dashboard/src/types/marketing.ts`)**
```ts
export interface Coupon {
    usageLimit: number | null;      // null = ilimitado
    usageLimitPerUser: number;
}
export interface CreateCouponDTO { maxUsage?: number | null; }
export interface CouponStrip { enabled: boolean; coupon: CouponStripCoupon | null; }
export interface CouponStripCoupon { id: string; code: string; discountType: 'PERCENTAGE' | 'FIXED'; discountValue: number; minPurchaseValue?: number; expiresAt?: string; }
```

### 4. Store — a faixa obedece o admin

`PublicCouponBanner` (já montado globalmente em `store/src/App.tsx`, junto do `FreeShippingBanner`)
deixa de buscar o "melhor cupom público" e passa a consumir `GET /api/catalog/coupons/strip`:

- `enabled == false` **ou** `coupon == null` → **não renderiza nada** (a faixa some da loja);
- com cupom → renderiza a frase do marquee com o **código clicável para copiar**;
- **correção de texto**: cupom `PERCENTAGE` → "Economize X%"; cupom `FIXED` → "Economize R$ X,00"
  (hoje o componente sempre escreve "%", o que exibiria "10%" para um cupom de R$ 10,00).

---

## Critérios de Aceitação

### Backend — faixa de cupom
- [ ] `GET /api/catalog/coupons/strip` responde 200 **sem autenticação**
- [ ] Faixa desativada → `coupon: null` na resposta pública
- [ ] Faixa ativada **sem** cupom selecionado → `coupon: null`
- [ ] Faixa ativada **com** cupom → devolve o cupom com código e desconto
- [ ] `PUT` com `couponId` inexistente → 404
- [ ] `PUT` com `couponId: null` → limpa a seleção
- [ ] `PUT` sem autenticação → 401; com `ROLE_CUSTOMER` → 403; com `ROLE_ADMIN` → 200
- [ ] `GET /api/admin/marketing/coupon-strip` exige ADMIN
- [ ] Excluir o cupom selecionado → a faixa fica sem cupom (`ON DELETE SET NULL`)
- [ ] Migration V12 aplica sem erro no boot (Flyway)

### Backend — limite ilimitado
- [ ] `POST` com `maxUsage: null` → criado com `usageLimit == null` (sem limite)
- [ ] `POST` com `maxUsage: 0` → 400/422 (rejeitado)
- [ ] `PUT` com `maxUsage: null` → cupom passa a ser ilimitado
- [ ] Cupom ilimitado continua **válido** mesmo com `usedCount` alto (`validate` → `valid: true`)

### Dashboard
- [ ] O toggle "Faixa de cupom" fica **na mesma linha** do botão "+ Criar Cupom" (toggle antes do botão)
- [ ] Toggle desligado → o espaço da faixa **não aparece** e o ícone "+" some da coluna de ação
- [ ] Toggle ligado → o espaço da faixa aparece (lista, 1 linha máx.)
- [ ] "+" adiciona o cupom à faixa (substitui o anterior) e a faixa passa a ter 1 linha
- [ ] Lixeira remove o cupom da faixa
- [ ] Arrastar da tabela para a faixa adiciona; arrastar da faixa para a tabela remove
- [ ] Coluna "Usos" mostra "ilimitado" quando o cupom não tem limite total
- [ ] Toggle "Ilimitado" no modal: ligado → input some e `maxUsage` vai como `null`
- [ ] Toggle "Ilimitado" desliga → input aparece com o valor atual
- [ ] "Limite por Usuário" **inalterado** (mesmo campo, mesmo comportamento)
- [ ] Feedback de loading/sucesso/erro e estado vazio na área da faixa

### Store
- [ ] A faixa **não aparece** quando o toggle está desligado
- [ ] A faixa **não aparece** quando não há cupom selecionado
- [ ] A faixa aparece com o **código do cupom escolhido pelo admin** (não o "melhor" automático)
- [ ] Cupom de valor fixo exibe "R$ X,00" (não "%")

### Qualidade
- [ ] `mvn clean compile` sem erros (Checkstyle + PMD limpos)
- [ ] Suíte de testes do backend verde
- [ ] `npm run typecheck` e `npm run lint` limpos em store e dashboard
- [ ] Testes unitários de store e dashboard verdes
- [ ] `docs/spec/coupon-strip.md` reflete 100% da implementação

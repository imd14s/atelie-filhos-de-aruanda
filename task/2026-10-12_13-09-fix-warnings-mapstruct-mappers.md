# Correção dos avisos MapStruct "Unmapped target property" nos mappers de persistência

**Data de Criação:** 2026-10-12 13:09
**Agente:** OpenCode
**Status:** concluída

---

## Contexto

A compilação do backend (`mvn compile`, Java 21 / Spring Boot 3.2.1 / MapStruct 1.6.3) emite 8 avisos
`[WARNING] Unmapped target property: ...` em 6 mappers de persistência, além do aviso
`Implicitly compiled files were not subject to annotation processing`.

O MapStruct compara **propriedades Java** (getters/setters/builder), não campos. A política padrão é
`unmappedTargetPolicy = WARN`: quando a classe de **destino** tem propriedade sem origem correspondente
na de origem, ele avisa e deixa o alvo com o valor padrão (`null`).

## Problema (causa raiz — análise completa)

Dos 8 avisos / 9 propriedades:

### 🔴 Duas lacunas reais (perda silenciosa de dados)

| Mapper | Método | Propriedade | Causa | Impacto hoje |
|--------|--------|-------------|-------|--------------|
| `BlogPersistenceMapper` | `toDomain(BlogPostProductEntity)` | `id` | entidade expõe `linkId` (campo `linkId`, coluna `id`); domínio expõe `id` → nomes divergem | `BlogPostProduct.getId()` = `null` ao ler do banco. Latente: nenhum código lê esse id hoje (só `productId`), mas é inconsistente com `BlogMapper.toDomainProduct` (camada de API), que **preenche** o id |
| `AbandonedCartPersistenceMapper` | `toDomain(AbandonedCartConfigEntity)` | `id` | entidade expõe `abandonedConfigId`; domínio expõe `id` | `GET/PUT /api/marketing/abandoned-carts` devolve `id: null` mesmo com registro salvo (o `toEntity` também descarta o id gerado). Sem impacto visual no dashboard (`AbandonedCartSettings` nem declara `id`), mas é erro de contrato |

### 🟡 Seis avisos redundantes (aliases que gravam no mesmo campo já mapeado)

| Mapper | Método | Propriedade | Por que é redundante |
|--------|--------|-------------|----------------------|
| `ServiceProviderPersistenceMapper` | `toDomain` | `providerId` | entidade expõe `getId()/setId()`; domínio tem `setProviderId` **e** `setId` (alias). Confirmado no `*Impl.java` gerado: `serviceProvider.id(entity.getId())` preenche certo |
| `ServiceProviderPersistenceMapper` | `toDomain` | `title` | `setTitle()` do domínio faz `this.name = title` (alias de `name`) |
| `ProductPersistenceMapper` | `toDomainVariant` | `variantId` | builder do domínio tem `id()` **e** `variantId()` (ambos gravam `id`) |
| `EmailCampaignPersistenceMapper` | `toDomain` | `title` | `setTitle()` faz `this.name = title` (alias) |
| `EmailSignaturePersistenceMapper` | `toDomain` | `title` | mesmo padrão (alias de `name`) |
| `EmailSignaturePersistenceMapper` | `toEntity` | `signatureId` | `@GeneratedValue` preenche no banco |
| `AbandonedCartPersistenceMapper` | `toEntity` | `abandonedConfigId` | `@GeneratedValue` preenche no banco |

### Aviso `Implicitly compiled files were not subject to annotation processing` — NÃO será alterado

Causa comprovada no `target/`: o `inputFiles.lst` do javac tem 870 arquivos, **todos** de `src/main/java`
e **zero** de `target/generated-sources`; existem 22 `*MapperImpl.java` gerados pelo MapStruct em
`target/generated-sources/annotations` com seus 22 `.class` correspondentes. Os `*Impl.java` gerados em
tempo de compilação entram como compilação implícita e o javac avisa que não passaram por processamento
de anotações. **É benigno** (os `*Impl` não têm anotações a processar) — aceito e documentado.

### Descartado

- `unmappedTargetPolicy = IGNORE` global: zeraria o log mas esconderia futuras lacunas reais. ❌

---

## Escopo

1. Corrigir as 2 lacunas reais com `@Mapping(target = "id", source = "...")`.
2. Zerar os 6 avisos de alias com `@Mapping(target = "...", ignore = true)` explícito.
3. Validar com build limpo + suíte de backend (`scripts/backend.sh`).
4. Registrar na `docs/MEMORIA.md`.

**Fora de escopo:** aviso de compilação implícita (benigno) e remoção dos arquivos lixo commitados na
raiz do `backend/` (`DbChecker.java`, `DbVariantChecker.java`, `ReviewFailReason.java`, `scratch/*`) —
não causam nenhum aviso (fora de `src/main/java`, sem `.class` correspondente). A remoção foi
autorizada e executada na branch `chore/remover-arquivos-lixo-backend` (commit seguinte).

**Gate `pre-push` completo:** a suíte **inteira** estoura `OutOfMemoryError: Java heap space` nesta
máquina (3,8 GB → heap padrão ~950 MB) — limitação de ambiente, não regressão. Decisão do usuário:
validar apenas os testes impactados. Resultado: **233 testes, 0 falhas, 0 erros, BUILD SUCCESS**.

---

## Arquivos a Modificar

| Arquivo | Ação |
|---------|------|
| `backend/.../persistence/blog/mapper/BlogPersistenceMapper.java` | `@Mapping(target = "id", source = "linkId")` em `toDomain(BlogPostProductEntity)` |
| `backend/.../persistence/marketing/mapper/AbandonedCartPersistenceMapper.java` | `@Mapping(target = "id", source = "abandonedConfigId")` em `toDomain`; `@Mapping(target = "abandonedConfigId", ignore = true)` em `toEntity` |
| `backend/.../persistence/service/mapper/ServiceProviderPersistenceMapper.java` | `ignore` de `providerId` e `title` em `toDomain` (+ import `Mapping`) |
| `backend/.../persistence/product/mapper/ProductPersistenceMapper.java` | `@Mapping(target = "variantId", ignore = true)` em `toDomainVariant` |
| `backend/.../persistence/marketing/mapper/EmailCampaignPersistenceMapper.java` | `@Mapping(target = "title", ignore = true)` em `toDomain` |
| `backend/.../persistence/marketing/mapper/EmailSignaturePersistenceMapper.java` | `ignore` de `title` em `toDomain` e de `signatureId` em `toEntity` (+ import `Mapping`) |
| `docs/MEMORIA.md` | Novo registro no topo (sintoma, causa raiz, decisão, validação) |

**Não modificar:** testes, configs (`checkstyle`, `pmd`, `pre-push`, `pom.xml`), demais mappers.

---

## Especificação Técnica

### 1. BlogPersistenceMapper

```java
@Mapping(target = "id", source = "linkId")
BlogPostProduct toDomain(BlogPostProductEntity entity);
```
Regra: o domínio passa a receber o `linkId` (coluna `id`) como `id` — igual ao `BlogMapper` da camada de API.

### 2. AbandonedCartPersistenceMapper

```java
@Mapping(target = "id", source = "abandonedConfigId")
AbandonedCartConfig toDomain(AbandonedCartConfigEntity entity);

@Mapping(target = "abandonedConfigId", ignore = true)
AbandonedCartConfigEntity toEntity(AbandonedCartConfig domain);
```
No `toEntity` o `ignore` só torna explícito o comportamento atual (`@GeneratedValue` gera o id).

### 3–6. Mappers de alias

`@Mapping(target = "<alias>", ignore = true)` na assinatura afetada. **O `ignore` é seguro somente se a
propriedade real continuar sendo mapeada** — validação obrigatória: conferir após o build que os
`*MapperImpl.java` gerados continuam chamando `setId(...)` / `.id(...)` / `name` normalmente.

---

## Validação (Critérios de Aceitação)

1. `cd backend && mvn clean compile` → **zero** `[WARNING] Unmapped target property` (o aviso de
   "implicitly compiled" pode persistir — é o esperado e documentado). ✅
2. Conferir os `*MapperImpl.java` gerados: `serviceProvider.id(entity.getId())`, `setId(...)`, `name`
   continuam presentes nos mappers afetados. ✅
3. `./scripts/backend.sh` → compilação + testes + checkstyle + PMD verdes (usa H2, não precisa de Postgres).
4. Nenhuma mudança em testes. ✅

### Resultado (2026-10-12)

- `mvn clean compile` → `BUILD SUCCESS`, **zero** `Unmapped target property` (eram 8) e **zero**
  `Implicitly compiled files` no build limpo.
- Checkstyle **0 violações**, PMD ok, impsort ok.
- **Testes impactados** (15 classes dos mappers alterados: blog, carrinho abandonado, e-mails,
  variantes de produto, provider de serviço) → **233 testes, 0 falhas, 0 erros, `BUILD SUCCESS`**.
- Suíte **completa** (`mvn test -ff`) → 247 testes, **0 falhas de asserção**, mas 7 erros
  `java.lang.OutOfMemoryError: Java heap space` no bootstrap dos contextos Spring
  (`CheckoutControllerTest`, `CheckoutControllerIntegrationTest`, `UserProfileControllerIntegrationTest`).
  **Diagnóstico:** estoura mesmo com todos os serviços locais fechados — o heap padrão da JVM é ~¼ da
  RAM (3,8 GB → ~950 MB) e não sustenta a suíte inteira + agente JaCoCo. Reexecução isolada das classes
  afetadas: **verdes**. **Decisão:** gate `pre-push` completo **não** roda nesta máquina; validar os
  testes impactados por mudança (feito acima). **Lição:** OOM no carregamento de contexto = limite de
  memória do ambiente, não regressão — reexecute só as classes afetadas para confirmar.
- Nenhum teste foi alterado (regra 2 do AGENTS.md).

---

## Restrições

- Branch `fix/mapstruct-unmapped-target-warnings` criada a partir de `dev` em **worktree**
  (nunca alterar `dev`/`main` diretamente).
- Commits atômicos.
- Tolerância zero a `any`/`@ts-ignore` (não se aplica — backend Java).
- Não modificar testes nem configs (`checkstyle`, `pmd`, `pre-push`).

## Lições/Referências

- **MEMORIA:** MapStruct vê getters/setters/builder, não campos — aliases (`setTitle`, `variantId()`)
  viram propriedades "fantasma" e geram aviso mesmo sem perda de dados.
- **MEMORIA:** aviso `Implicitly compiled files...` é inerente ao Maven + MapStruct (fontes gerados fora
  do `inputFiles.lst`), benigno.

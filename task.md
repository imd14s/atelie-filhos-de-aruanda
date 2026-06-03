# 🛡️ Plano de Adequação LGPD — Ateliê Filhos de Aruanda

> Origem: auditoria LGPD (skill `.agents/skills/lgpd-compliance.md`) sobre `store/` e `backend/`.
> Base legal: Lei nº 13.709/2018 (LGPD) + Lei nº 15.352/2026 (reforço ANPD) + Guia de Cookies da ANPD.
> Cada `TASK` abaixo é **autocontida** e pode ser executada por um agente independente.

---

## ⚙️ Regras de execução (valem para TODAS as tasks)

Conforme `.agents/workflows/pre.md` e `docs/MASTER_INDEX.md`:

1. **Worktree + branch a partir de `dev`** (diretório externo). Ex.:
   `git worktree add -b lgpd/<slug> ../lgpd-<slug> dev` e então `cd ../lgpd-<slug>`.
2. **Nunca** trabalhar direto em `dev` ou `main`. Merge só com autorização do usuário.
3. **Nunca** modificar testes existentes sem explicar e pedir autorização. Testes são fonte de verdade.
4. **Nunca** modificar `checkstyle.xml`, `pmd.xml`, `eslint.config.js`, `pre-push.sh`.
5. **Backend só com autorização** (regra de `pre.md`). As tasks 03/04/05 tocam backend → pedir OK antes de codar.
6. Código em **inglês**, `camelCase`, nomes ≥ 4 chars (exceções: `sku,url,cep,api,cpf,cnpj,gtin`), **comentar cada função** (o que faz, espera, retorna).
7. **Teste de regressão obrigatório na mesma branch** (memória `feedback_regression_tests_for_bug_fixes`). Provar que o teste tem dente.
8. Validar: rodar testes da task no worktree; depois `./scripts/backend.sh` (backend) e os scripts/jest/playwright (store).
9. Hierarquia de verdade: Banco → Testes Backend → Backend → Testes Frontend → Frontend.
10. **No PR/commit, declarar a base legal** de cada fluxo de dado tocado (exigência da skill §1). Não incluir payloads de vulnerabilidade em commits públicos (skill §7).
11. Atualizar `docs/` afetadas e registrar aprendizados em `docs/MEMORIA.md`.

### Ordem e dependências
- **TASK 01** e **TASK 02** (store puro) — independentes, podem rodar em paralelo.
- **TASK 03** (backend, mascaramento) — independente.
- **TASK 04** (consentimento) e **TASK 05** (criptografia) — **ambas tocam `User`/`UserEntity`/`UserPersistenceMapper` e migrations Flyway**. Rodar **em série** (05 depois de 04, ou coordenar) para evitar conflito de migration e de mapper. Resolver merge na ordem de aprovação.

---

## ✅ TASK 01 — Banner de cookies + gate de consentimento no Google Analytics (store)

> 🟢 **STATUS: CONCLUÍDA E MERGEADA NA `dev`** (merge `84d309501`; commit `899224a71`). Validado: jest 333/333, tsc/eslint, build de produção. Branch e worktree removidos.

**Severidade:** 🔴 Crítico (Score 19). Maior risco de descoberta (visível no DevTools sem login).
**Base legal:** Guia de Cookies ANPD — cookies analíticos exigem consentimento prévio (skill §5).
**Branch sugerida:** `lgpd/cookie-consent` → worktree `../lgpd-cookie-consent`.

### Abordagem escolhida pelo usuário: **Google Consent Mode (SEM remover nada)**
⛔ **Proibido remover/apagar** qualquer script, ID (`G-PV88B2GK4R`) ou linha existente. O analytics permanece onde está; apenas passa a **iniciar negado** e só é liberado após consentimento (`gtag('consent','update',...)`). Toda remoção exige autorização explícita do usuário.

### Problema atual (confirmado)
- `store/index.html:25-33` carrega `gtag.js` (ID fixo `G-PV88B2GK4R`) e executa `gtag('config', ...)` **no boot, sem estado de consentimento** → grava cookie `_ga` antes do opt-in.
- O ID `G-PV88B2GK4R` aparece também em `store/src/components/ScrollToTop.tsx:20` (`gtag('config', ...)` a cada troca de rota) — **manter**.
- `store/src/App.tsx:13,64-66` chama `initDynamicAnalytics()` (de `store/src/utils/gtag.ts`), que injeta `gtag.js` dinâmico (ID vindo de `/config/public/analytics`) **sem checar consentimento**.
- `store/src/App.tsx` **não tem banner de cookies**.

### Passos
1. **Consent Mode no `store/index.html`** — **sem remover linhas**. Inserir, **antes** do `gtag('config', 'G-PV88B2GK4R')` existente (linha 32), o default negado:
   ```js
   gtag('consent', 'default', { analytics_storage: 'denied', ad_storage: 'denied' });
   ```
   O `gtag('config', ...)` e o `<script gtag.js>` permanecem intactos. Com o default negado, o GA carrega mas **não grava cookie/armazenamento** até o `update`. Os `preconnect`/`dns-prefetch` (linhas 12,15) permanecem.
2. Criar **serviço de consentimento de cookies**: `store/src/utils/cookieConsent.ts` com:
   - Categorias: `necessarios` (sempre on), `funcionais`, `analiticos`, `marketing`.
   - Persistência em **cookie próprio first-party sem PII** (ex.: `afa_cookie_consent`), validade **12 meses**, versionado (`policyVersion`) para re-solicitar ao mudar a política.
   - Funções: `getConsent()`, `setConsent(prefs)`, `hasConsent(category)`, `acceptAll()`, `rejectNonEssential()`, `clearConsent()`. Comentar cada função.
3. Criar componente **`store/src/components/CookieConsentBanner.tsx`**:
   - Três botões com **destaque equivalente** (sem dark pattern): `Aceitar todos`, `Rejeitar não essenciais`, `Gerenciar preferências`.
   - "Gerenciar preferências" abre painel com toggles por categoria (necessários travado em on).
   - Links para `/privacidade` (Política de Privacidade) e `/cookies` (Política de Cookies) — ver TASK 02 (usar os paths mesmo que a página venha depois).
   - Seguir `.agents/skills/ui-ux.md` (ler antes) e tokens de tema existentes (`--azul-profundo`, `--dourado-suave`).
4. Renderizar o banner em `store/src/App.tsx` dentro de `AppContent` (só exibe se não houver consentimento salvo da versão atual).
5. **Ligar o banner ao Consent Mode** (sem remover nada):
   - Ao **aceitar analíticos**: `window.gtag('consent', 'update', { analytics_storage: 'granted' })` (e `ad_storage: 'granted'` se marketing aceito).
   - Ao **recusar**: manter `denied` (não chamar update, ou update explícito para `denied`).
   - Na carga inicial, se já houver consentimento salvo de visita anterior, reaplicar o `update` correspondente.
6. **Coordenar o carregador dinâmico** `store/src/utils/gtag.ts` com o consentimento: como o Consent Mode já bloqueia o armazenamento globalmente, `initDynamicAnalytics()` pode permanecer, mas para evitar injetar um **segundo** `gtag.js` antes do opt-in, fazer a chamada em `App.tsx:65` ocorrer (a) no mount só se já consentido e (b) reagir ao evento de consentimento concedido (ex.: `window.addEventListener('cookie-consent-changed', ...)`). **Não remover** `initDynamicAnalytics` nem o `config` dinâmico.
7. Os helpers (`trackViewItem`, `trackAddToCart`, `trackBeginCheckout`, `trackPurchase`) e o `gtag('config',...)` do `ScrollToTop.tsx:20` continuam intactos; sob Consent Mode negado eles não geram armazenamento até o `update`. Confirmar e cobrir com teste.

### Testes (obrigatórios)
- **Unit (Jest)** `store/src/utils/cookieConsent.test.ts`: persistência, expiração 12m, versão, accept/reject.
- **Unit (Jest)** `store/src/components/CookieConsentBanner.test.tsx`: render dos 3 botões, ação de cada um, painel de preferências.
- **E2E (Playwright)** `store/tests-e2e/cookie-consent.spec.ts` (DDT, `securityLevel: 'HIGH'`):
  - Cenário 1: primeira visita → **NENHUM cookie `_ga`/`_gid`** antes de consentir (sob Consent Mode o `gtag.js` pode estar presente, mas **não pode haver cookie/armazenamento de analytics**).
  - Cenário 2: clicar `Rejeitar não essenciais` → continua sem cookie `_ga`/`_gid`.
  - Cenário 3: clicar `Aceitar todos` → após o `consent update`, o cookie `_ga` passa a existir.
  - Cenário 4: recarregar após aceitar → não mostra banner de novo (consentimento persistido) e mantém `granted`.
  - **Dente do teste:** provar que sem o `consent default: denied` o cenário 1 falha (cookie `_ga` aparece no boot).

### Critérios de aceite
- Nenhum cookie de analytics (`_ga`/`_gid`) antes do opt-in (Consent Mode `denied` por padrão).
- Nada foi removido do projeto: script GA, ID `G-PV88B2GK4R`, `ScrollToTop` e `gtag.ts` permanecem.
- Banner acessível (teclado, ARIA), sem dark pattern, 3 ações equivalentes.
- Consentimento persiste 12 meses e re-solicita ao mudar `policyVersion`.

### Não fazer
- **Não remover/apagar** scripts, o ID `G-PV88B2GK4R`, `ScrollToTop.tsx`, `index.html` ou `gtag.ts` — qualquer deleção exige autorização explícita do usuário.
- Não pré-marcar nenhuma categoria além de `necessarios`.
- Não tocar backend.

---

## ✅ TASK 02 — Política de Privacidade + Política de Cookies + Encarregado (DPO) no Footer (store)

> 🟢 **STATUS: CONCLUÍDA E MERGEADA NA `dev`** (merge `42302a8f8`; commit `3f95b257f`). DPO definido: `mundodearuanda@gmail.com`. Validado: jest 345/345, tsc/eslint, build de produção. Branch e worktree removidos.

**Severidade:** 🔴 Crítico (Score 18). Derruba dois críticos (ausência de Política de Privacidade e de contato do DPO).
**Base legal:** Art. 9º (transparência/livre acesso), Art. 41 (Encarregado), skill §8.
**Branch sugerida:** `lgpd/privacy-pages` → worktree `../lgpd-privacy-pages`.

### Problema atual (confirmado)
- Só existe `/termos` (`store/src/pages/TermsOfUsePage.tsx`, rota em `App.tsx:86`). **Não há** Política de Privacidade, Política de Cookies nem contato do Encarregado.
- `Footer.tsx` (coluna "Suporte", linhas 228-231) lista só `Termos de Uso`. CNPJ no rodapé: `36.720.385/0001-09` (linha 280). E-mail de contato: `mundodearuanda@gmail.com` (linha 250).

### Passos
1. Criar **`store/src/pages/PrivacyPolicyPage.tsx`** (`/privacidade`). Conteúdo mínimo (skill §1, §4, §9, §10):
   - Identidade do controlador (Ateliê Filhos de Aruanda, CNPJ 36.720.385/0001-09).
   - Dados coletados e **finalidade + base legal** por categoria (cadastro/checkout = execução de contrato; CPF na NF = obrigação legal; newsletter/marketing = consentimento).
   - Direitos do titular (Art. 18) e **como exercê-los** (apontar para a área logada / canal do DPO).
   - Compartilhamento com operadores (MercadoPago, MelhorEnvio, Google Analytics, SMTP, Gemini) e **transferência internacional** (GA/Gemini → EUA).
   - Prazos de retenção por categoria (pedido 5 anos fiscal; carrinho 6 meses; analytics 12 meses).
   - **Contato do Encarregado (DPO):** nome/canal/e-mail. ⚠️ Se o usuário ainda não definiu o DPO, **sinalizar e pedir o dado** antes de publicar (placeholder não satisfaz Art. 41).
2. Criar **`store/src/pages/CookiePolicyPage.tsx`** (`/cookies`): categorias de cookies, finalidade, duração, como gerenciar (link para reabrir o painel da TASK 01).
3. Registrar rotas em `store/src/App.tsx` (lazy import + `<Route>`), seguindo o padrão das linhas 27/86.
4. Atualizar `store/src/components/Footer.tsx`, coluna "Suporte" (após linha 231): adicionar
   `Política de Privacidade` (`/privacidade`), `Política de Cookies` (`/cookies`) e `Encarregado de Dados (DPO)` (link para `/privacidade#encarregado` ou página própria).
5. Usar `TermsOfUsePage.tsx` como **referência de layout/estilo** e seguir `.agents/skills/ui-ux.md`.
6. Documentar em `docs/` (ou `docs/spec/`) o ROPA inicial (skill §12) referenciado pela política — pode ser stub a evoluir.

### Testes (obrigatórios)
- **Unit (Jest)** para cada página: render dos blocos obrigatórios (controlador, direitos, DPO, retenção).
- **Unit (Jest)** `Footer.test.tsx` (já existe — **não modificar o existente sem autorização**; criar asserts novos em arquivo complementar ou pedir OK): links `/privacidade`, `/cookies`, DPO presentes e clicáveis.
- **E2E (Playwright)**: navegação Footer → cada política renderiza 200 e mostra o contato do DPO.

### Critérios de aceite
- `/privacidade`, `/cookies` acessíveis e linkadas no Footer.
- Contato do Encarregado publicamente acessível (skill §8).

### Não fazer
- Não inventar dados do DPO — pedir ao usuário.
- Não tocar backend.

---

## ✅ TASK 03 — Mascaramento de PII em logs (backend)

> 🟢 **STATUS: CONCLUÍDA E MERGEADA NA `dev`** (merge `b24fc6825`; commit `f6b7d27e5`). Validado: `./scripts/backend.sh` 100% (4091 testes, 0 falhas; checkstyle + PMD + ArchUnit OK). Branch e worktree removidos.

**Severidade:** 🔴 Crítico (Score 16). Fix mecânico, alto retorno jurídico.
**Base legal:** Art. 46-49 (segurança), skill §2 (proibido logar PII bruta).
**Branch sugerida:** `lgpd/log-masking` → worktree `../lgpd-log-masking`.
**⚠️ Backend — pedir autorização antes de codar (regra `pre.md`).**

### Problema atual (confirmado — logs com PII em claro)
- `application/service/user/UserProfileService.java:106,110,116,122` → loga **documento (CPF/CNPJ)** e **celular** em claro.
- `application/service/auth/AuthService.java:272,280,330,338,473,478,527,531` → e-mail em claro.
- `application/service/checkout/CheckoutService.java:67` → e-mail do principal.
- `application/service/marketing/NewsletterService.java:45,54,59,66,74` → e-mail.
- `api/payment/CustomerCardController.java:57,93,98,133` → e-mail.
- `infrastructure/service/GoogleAuthService.java:79,128,132` → e-mail.
- `application/service/auth/UserApplicationService.java:40,47` → e-mail.
- `application/service/auth/PasswordResetService.java:56,82` → e-mail.

### Passos
1. Criar utilitário **`infrastructure/security/PiiMaskingUtil.java`** (ou em `domain/common` se respeitar dependências do Clean Arch / ArchUnit — verificar antes). Métodos puros, comentados:
   - `maskEmail("joao@dominio.com")` → `j***@dominio.com`
   - `maskDocument("12345678901")` → `***.***.***-01` (CPF) / formato análogo CNPJ
   - `maskPhone("11963212172")` → `(11) *****-2172`
   - Null-safe.
2. Substituir **todas** as ocorrências acima para passar valores mascarados ao logger. Não remover o log inteiro — preservar utilidade de diagnóstico com valor mascarado.
3. Varredura final: `grep -rnE 'log\.(info|debug|warn|error).*(getEmail|getDocument|getCellphone|email|cpf|phone)'` no backend para garantir cobertura (incluir os listados acima e quaisquer novos).
4. Não logar **senha, token, CPF completo, PAN** em nenhuma hipótese.

### Testes (obrigatórios)
- **Unit (JUnit)** `PiiMaskingUtilTest.java`: casos CPF/CNPJ, e-mail, telefone, null, strings curtas/inválidas.
- **Regressão**: teste que captura o log (ex.: `OutputCaptureExtension` ou logback `ListAppender`) em ao menos `UserProfileService` e `AuthService`, asseverando que **CPF/e-mail bruto NÃO aparece** e o mascarado aparece. Provar o dente (sem o mask, o teste falha).

### Critérios de aceite
- Nenhum log emite e-mail/CPF/celular em claro.
- `./scripts/backend.sh` verde (checkstyle/pmd/archunit/testes).

### Não fazer
- Não mexer em contratos de API nem em `pmd.xml`/`checkstyle.xml`.

---

## ✅ TASK 04 — Consentimento granular + `ConsentLog` (backend + store)

**Severidade:** 🔴/🟠 (Scores 18 e 14 unificados). Exige back + front.
**Base legal:** Art. 7º/8º/11 (consentimento granular e revogável); prova de consentimento.
**Branch sugerida:** `lgpd/consent-log` → worktree `../lgpd-consent-log`.
**⚠️ Backend — pedir autorização. Coordenar com TASK 05 (ambas tocam `User`/migrations).**

### Problema atual (confirmado)
- `store/src/components/AuthModal.tsx` (cadastro) **não tem checkbox** de aceite (Termos/Privacidade/Marketing).
- Newsletter (`Footer.tsx`, `ProfilePage.tsx`) é opt-in por botão, **sem prova de consentimento**.
- `domain/marketing/model/NewsletterSubscriber.java` guarda só `subscribedAt` — **sem IP, versão do texto, identificador do formulário**.
- Domínio `domain/audit/` existe (`AuditLog`, `AuditAction{CREATE,UPDATE,DELETE,LOGIN,LOGOUT}`, `AuditResource`, `AuditGateway`) mas é **genérico** e não modela consentimento.

### Passos — Backend (Clean Architecture / hexagonal, igual ao pacote `audit`)
1. Criar entidade de domínio **`domain/consent/model/ConsentLog.java`** (imutável, `@Builder`): `id`, `userId` (nullable p/ lead anônimo), `email`, `consentType` (enum `TERMS|PRIVACY|MARKETING|NEWSLETTER|COOKIES`), `granted` (boolean), `policyVersion`, `formIdentifier`, `ipAddress`, `userAgent`, `createdAt`.
2. `domain/consent/gateway/ConsentGateway.java` (porta): `save(ConsentLog)`, `findByUserId(...)`, `findByEmail(...)`.
3. Persistência em `infrastructure/persistence/consent/`: `ConsentLogEntity`, `JpaConsentLogRepository`, gateway impl, MapStruct mapper (espelhar `audit`/`auth`).
4. **Migration Flyway**: `src/main/resources/db/migration/V2__consent_log.sql` (tabela `consent_log` imutável — sem update). Conferir versão livre (existe `V1__init_schema.sql`).
5. Serviço `application/service/consent/ConsentService.java`: registra prova (timestamp, IP via `HttpServletRequest`, versão, form). Comentar funções.
6. Endpoints:
   - Persistir consentimento no **cadastro** (`AuthController`/`AuthService`) e na **inscrição da newsletter** (`NewsletterController`/`NewsletterService`).
   - `GET /api/v1/me/consents` (lista) e `POST /api/v1/me/consents` (conceder/revogar) — para a tela "Gerenciar consentimentos".
   - Revogação de marketing/newsletter grava `ConsentLog` com `granted=false` (não apaga histórico).
7. (Opcional, recomendado) Acrescentar a `NewsletterSubscriber`/sua tabela os campos de prova OU referenciar `ConsentLog` — escolher uma fonte de verdade e documentar.

### Passos — Store
1. `AuthModal.tsx` (cadastro): **checkboxes SEPARADOS, nenhum pré-marcado**: aceite dos Termos (`/termos`), aceite da Política de Privacidade (`/privacidade`), e (separado, opcional) comunicações de marketing. Bloquear submit sem Termos+Privacidade. Enviar os aceites ao backend no registro.
2. `ProfilePage.tsx`: seção **"Gerenciar consentimentos"** (paridade de UX p/ revogação — skill §3) consumindo `GET/POST /api/v1/me/consents`. Reusar o toggle de newsletter já existente (linhas ~326-342) integrando ao novo endpoint.
3. Service no store para os endpoints de consentimento.

### Testes (obrigatórios)
- **Backend Unit/Integração**: `ConsentService` grava IP/versão/form; revogação cria registro `granted=false`; cadastro sem aceite obrigatório é rejeitado.
- **Backend**: teste de que a tabela `consent_log` não permite perder histórico (append-only).
- **Store Unit (Jest)** `AuthModal.test.tsx` (não alterar asserts existentes sem OK): submit bloqueado sem Termos/Privacidade; payload inclui os aceites.
- **E2E (Playwright)**: cadastro com consentimento → registro persistido; revogar marketing no perfil → status reflete e log append-only.

### Critérios de aceite
- Consentimento granular, não pré-marcado, com prova (timestamp/IP/versão/form) persistida.
- Caminho de revogação disponível na área logada.

### Não fazer
- Não coletar dados sensíveis (Art. 11). Não reaproveitar `AuditLog` para consentimento (modelo dedicado).

---

## ✅ TASK 05 — Criptografia em repouso de documento (CPF/CNPJ) e celular (backend)

**Severidade:** 🟠 Alto (Score 15).
**Base legal:** Art. 46 (segurança), skill §6 (CPF criptografado/tokenizado em repouso).
**Branch sugerida:** `lgpd/encrypt-pii-at-rest` → worktree `../lgpd-encrypt-pii`.
**⚠️ Backend — pedir autorização. Coordenar com TASK 04 (ambas tocam `User`/`UserEntity`/mapper/migrations).**

### Problema atual (confirmado)
- `domain/auth/model/User.java:40-41` e `infrastructure/persistence/auth/entity/UserEntity.java:177-184` → `cellphone` e `document` são `String` em claro, **sem criptografia**.
- Já existe **`infrastructure/security/EncryptionUtility.java`** (`Encryptors.text`, lê `app.encryption.key`/`app.encryption.salt`). Hoje **não é usado por ninguém**.
- `document` **não** é usado em query JPA (sem `findByDocument`); é lido por `getDocument()` e enviado ao MercadoPago via `request.getCustomerDocument()` (vem do checkout, não da coluna `users.document`). → Criptografar a coluna é seguro (não quebra busca por igualdade).

### Passos
1. Criar **`AttributeConverter<String,String>`** JPA em `infrastructure/persistence/converter/EncryptedStringConverter.java` que usa `EncryptionUtility` em `convertToDatabaseColumn`/`convertToEntityAttribute`. Comentar funções. (Como não há query por igualdade nesses campos, o `Encryptors.text` não-determinístico serve; se no futuro precisar consultar, migrar para `Encryptors.queryableText`.)
   - ⚠️ `EncryptionUtility` precisa ser acessível ao converter (converters JPA não são beans Spring por padrão — usar `@Converter` + `EncryptionUtility` via `ApplicationContextProvider`/`@Configurable` ou um holder estático inicializado no boot). Definir a abordagem e documentar.
2. Anotar em `UserEntity.java` os campos `document` e `cellphone` com `@Convert(converter = EncryptedStringConverter.class)`. Conferir tamanho da coluna (texto cifrado é maior) → ajustar `@Column(length = ...)`.
3. **Migration Flyway de backfill** `V3__encrypt_user_pii.sql` (ou step de migração em código se SQL puro não conseguir cifrar): aumentar tamanho das colunas e **cifrar os valores já existentes em claro**. ⚠️ Sem backfill, o converter tentará decifrar texto plano e retornará null (o `decrypt` engole exceção). Definir estratégia: migração programática (ler claro → `encrypt` → salvar) executada uma vez, idempotente.
4. Garantir que pontos que **enviam** o documento a terceiros (ex.: `MercadoPagoGatewayAdapter`) recebam o valor **decifrado** — como o converter decifra ao carregar a entidade, `user.getDocument()` já retorna claro; validar que nenhum fluxo lê a coluna crua via SQL nativo.
5. Revisar `UserPersistenceMapper` (MapStruct) — mapeia String↔String, transparente ao converter; confirmar que nada quebra.

### Testes (obrigatórios)
- **Unit (JUnit)** `EncryptedStringConverterTest`: round-trip encrypt/decrypt, null-safe.
- **Integração (JPA, ex.: `@DataJpaTest`/Testcontainers)**: salvar `User` com CPF → ler **valor cru da coluna no banco e provar que NÃO é o CPF em claro**; ler via repositório → CPF correto. Provar o dente (sem `@Convert`, o valor cru = CPF e o teste falha).
- **Backfill**: teste de que registros legados em claro ficam cifrados e legíveis após a migração; idempotência.

### Critérios de aceite
- `users.document` e `users.cellphone` ilegíveis no banco; transparente na aplicação.
- Integração MercadoPago/fiscal continua recebendo documento válido.
- `./scripts/backend.sh` verde.

### Não fazer
- Não criptografar `email` (chave única/login — fora do escopo desta task).
- Não armazenar PAN de cartão (continua tokenizado no MP).

---

# 🛠️ Melhorias pós-LGPD (store)

## ✅ TASK 06 — Remover Google Gemini da Política de Privacidade (store)

> 🟢 **CONCLUÍDA E MERGEADA NA `dev`** (merge `8f0848ec6`). Validado: PrivacyPolicyPage 6/6, tsc, eslint. Branch/worktree removidos.

**Severidade:** correção de exatidão (a política descreve operador que NÃO trata PII do cliente).
**Branch:** `fix/privacy-remove-gemini` → worktree `../privacy-remove-gemini` (a partir de `dev`).

### Problema
`store/src/pages/PrivacyPolicyPage.tsx` cita o **Google Gemini** como operador e como transferência internacional. O Gemini só apoia geração de conteúdo do catálogo (lado admin) e **não trata dados pessoais do cliente** → informação incorreta/irrelevante na política.

### Passos
1. Remover o bullet (linha ~86): `Provedor de IA (Google Gemini) — apoio à geração de conteúdo do catálogo`.
2. Ajustar a frase de transferência internacional (linha ~90) para citar **apenas Google Analytics**.
3. Conferir que não restou nenhuma menção a Gemini em conteúdo voltado ao cliente (`grep -ri gemini store/src`).

### Testes / validação
- Ajustar o teste `PrivacyPolicyPage.test.tsx` se asseverar Gemini (não asseverava — confirmar). Rodar jest + tsc + eslint.

---

## ✅ TASK 07 — Footer: redistribuir links em mais colunas (store)

> 🟢 **CONCLUÍDA E MERGEADA NA `dev`** (merge `21e09ff9e`). 5 colunas (Navegação/Ajuda/Legal & Privacidade/Contato) com `items-start`. Validado: jest 350/350, tsc, eslint, build. Branch/worktree removidos.

**Decisão do usuário:** **manter o layout atual** (newsletter na coluna 1, coluna *Contato* intacta). Apenas corrigir a coluna *Navegação* e **distribuir os links** que hoje sobrecarregam a coluna "Suporte" em colunas temáticas.
**Branch:** `fix/footer-columns` → worktree `../footer-columns` (a partir de `dev`).

### Problema
`Footer.tsx` usa `md:grid-cols-4 gap-12`. A coluna "Suporte" acumulou 7 itens (ajuda + jurídico) após a LGPD, e o desbalanceamento de altura gera sensação de afastamento.

### Passos
1. Aumentar o grid para acomodar mais colunas de links (ex.: `md:grid-cols-5`), **sem** mover a Newsletter (coluna 1) nem alterar o layout da coluna *Contato*.
2. **Navegação** (corrigir/curar): Axé & Ética, Nossa História, Assinaturas, Blog.
3. Substituir a coluna única "Suporte" por DUAS colunas temáticas:
   - **Ajuda:** Fale Conosco, Perguntas Frequentes, Políticas de Envio, Trocas e Devoluções.
   - **Legal & Privacidade:** Termos de Uso, Política de Privacidade, Política de Cookies, Encarregado de Dados (DPO).
4. Alinhamento: `items-start` no grid, headings com altura uniforme, `space-y` igual entre listas, `gap` consistente. Mobile-first (empilha), a11y (`role="navigation"` + `aria-label` por bloco), **sem estilo inline**.

### Testes / validação
- Não alterar `Footer.test.tsx`/`Footer.lgpd.test.tsx` existentes sem autorização; criar asserts complementares se necessário (links Ajuda/Legal presentes e com `href` correto). jest + tsc + eslint + build.

---

## ✅ TASK 08 — SEO: URL da loja + findability (store)

> 🟢 **CONCLUÍDA E MERGEADA NA `dev`** (merge `abfdc5d77`). `/loja-de-artigos-religiosos` + redirect 301 (vercel.json + client), JSON-LD Organization/WebSite, sitemap/robots em `mundodearuanda.com.br`. Validado: jest 348/348, tsc, eslint, build; E2E migrados. Branch/worktree removidos.
> **Pendências pós-deploy (fora do código):** submeter sitemap no Google Search Console; sitemap dinâmico de produtos/categorias (evolução futura).

**Decisões do usuário:** domínio canônico = **`mundodearuanda.com.br`**. **URL `/loja-de-artigos-religiosos`**, **H1 "Loja de Artigos Religiosos"**, **title "Loja de Artigos Religiosos | Ateliê Filhos de Aruanda"**.
**Branch:** `feat/seo-store-url` → worktree `../seo-store-url` (a partir de `dev`).

### Achados (estudo)
- `/store` é genérica (sem keyword); H1 da `ShopPage` é "Loja de Axé". `/store` referenciado em ~15 lugares + `NavMenu` usa `/store?categoria=`.
- `public/sitemap.xml` desatualizado (falta `/privacidade`, `/cookies`, `/blog`, `/faq`, políticas; `/ethics` duplicado; sem produtos/categorias) e usa domínio `ateliefilhosdearuanda.com.br` (inconsistente).
- `vercel.json` só tem rewrite catch-all → sem 301 real.

### Passos
1. Renomear rota `/store` → `/loja-de-artigos-religiosos` em `App.tsx` e atualizar **todas** as ~15 referências + os links do `NavMenu` (`/store?categoria=` → novo slug).
2. **Redirect 301** de `/store` (e variantes antigas) para o novo slug (regra de host + componente de redirect no client para links externos indexados).
3. On-page: H1 com keyword + "axé"; `title`/`description`/Open Graph; breadcrumbs.
4. JSON-LD: `Organization` + `WebSite` (SearchAction) no layout; `Product` na ProductPage; `BreadcrumbList`; `ItemList` na listagem.
5. Sitemap: regenerar (idealmente dinâmico no build) com novas páginas + categorias + produtos; remover duplicata; **unificar domínio para `mundodearuanda.com.br`**; `robots.txt` apontando o sitemap correto.
6. `canonical` em todas as páginas usando `mundodearuanda.com.br`.
7. Pós-deploy: submeter sitemap no Google Search Console, solicitar reindexação, monitorar 404/redirects.

### Testes / validação
- E2E: `/store` redireciona para o novo slug; novo slug renderiza a ShopPage; NavMenu navega correto. Unit do redirect. jest + tsc + eslint + build.

---

## 📌 Itens fora deste plano (já OK ou ignoráveis por ora)
- Anonimização de pedidos na exclusão de conta: **já implementada** (`UserDeletionService.nullifyUserId`).
- `.env` **não versionado** (coberto por `.gitignore`). Senhas em BCrypt. PAN não armazenado. HMAC de webhook validado.
- Portabilidade/exportação de dados (Art. 18 — JSON/CSV), jobs de expurgo de carrinho/analytics, ROPA/RIPD completos: **próxima onda** (médios, baixa descoberta).

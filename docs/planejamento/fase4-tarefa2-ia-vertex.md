# Fase 4 — Tarefa 2: Gerar/Melhorar título e descrição via IA (Vertex AI)

## Objetivo final (o que o usuário quer)

Ao clicar em **"Gerar via IA"** no cadastro/edição de produto, o dashboard envia ao Vertex AI:
**imagem capa + título + descrição atual + prompt** (o prompt é configurado no dashboard e salvo no DB).
A IA devolve **um novo título e uma nova descrição** seguindo o modelo padrão (formato SEO "Saia de Cetim").

Regras inegociáveis:
1. **Não modificar a imagem capa** — ela é só entrada para a IA; nenhum arquivo de imagem é alterado/regravado.
2. **Não modificar as imagens da descrição** — se a descrição já tem `<img>`, eles são preservados intactos no
   texto retornado (a IA edita só o texto ao redor).
3. **Credencial Vertex editável pelo dashboard** — autenticação por **Service Account** (chave JSON, `type:
   service_account`). A credencial fica **no DB e é trocável pela tela de Configurações de IA**, sem editar `.env`
   nem reiniciar a API. (Service Account não tem a expiração automática de 30 dias do OAuth Web; só se troca quando
   o admin quiser girar a chave.)
4. **Travas anti-payload-gigante** — limitar o tamanho da imagem e da descrição enviadas e limitar o tamanho da
   resposta, para a chamada não estourar nem truncar/quebrar o JSON de retorno.

## Estado atual (já na `dev`, de refatorações antigas — nada disso atende a tarefa)

- Botão `ProductForm.tsx:1096` → `ProductService.generateDescription` cria um **produto temporário** só pra ter
  ID, chama `POST /products/{id}/ai-descriptions` (stub `AiContentService` — texto-placebo, sem imagem, sem
  template, só `description`) e **deleta** o produto.
- `GeminiIntegrationService` "real" existe mas **não está ligado a nada**, aponta para AI Studio (API key) e
  resolve a mídia por `Long.parseLong` (errado para as URLs `…/local-media/{uuid}.webp` deste projeto).
- Config de IA: tabela **`configuracoes_ia`** (`id, nome_ia, pre_prompt, timestamps`), domínio `AiConfig`,
  `AiConfigService`, `AiConfigController` (`/api/configs/ai`), tela `AiConfigPage` (só edita `prePrompt`).
  `AiConfigService.getGeminiApiKey()` lê `app.ai.gemini-api-key` do env. `saveConfig` faz `save` cru
  (sem upsert por nome → editar criaria linhas "Gemini" duplicadas).

## Pré-requisito GCP (uma vez, feito pelo usuário)

No projeto `n8nautomacao-484220`: habilitar a **Vertex AI API**; criar uma **Service Account** com o papel
`roles/aiplatform.user` ("Usuário do Vertex AI"); gerar e baixar a **chave JSON**. Esse JSON é o que será colado
no dashboard. (A credencial OAuth Web do n8n não é usada aqui.)

## Defaults confirmados
- **Modelo:** `gemini-2.5-flash` (multimodal, melhor custo-benefício). **Região:** `us-central1`. **Project:**
  derivado do campo `project_id` do JSON da Service Account (campo no DB sobrescreve se preenchido).

## Mudanças — Backend

### 1. Persistir a config Vertex no DB (credencial editável pelo dashboard)
- Migration Flyway **V4** (próxima; existem V1, V3) `ALTER TABLE configuracoes_ia ADD COLUMN`:
  `vertex_credentials TEXT`, `vertex_project_id VARCHAR`, `vertex_location VARCHAR`, `vertex_model VARCHAR`.
  Na mesma migration, **seed/upsert** da linha `nome_ia='Gemini'` com o `pre_prompt` = template Aruanda completo
  (ver §4) e defaults de location/model.
- Estender `AiConfigEntity`, `AiConfig` (domínio), `AiConfigPersistenceMapper`, `AiConfigRequest`/`AiConfigResponse`
  com os 4 campos.
- **Segredo:** `vertex_credentials` é secreto. No `AiConfigResponse` (GET `/configs/ai`) **mascarar** (ex.: devolver
  `hasCredentials: true` ou só os últimos 4 chars), **nunca** o JSON cru. No POST, se o campo vier vazio, **manter**
  o valor já salvo (não apagar). Os demais campos (project/location/model/prePrompt) voltam normalmente.
- `AiConfigService.saveConfig`: corrigir para **upsert por `nomeIa`** (buscar existente e reusar o `id`), evitando
  linhas duplicadas ao editar. Adicionar `getActiveVertexConfig()` retornando a config do DB.

### 2. Cliente Vertex (reescreve o `GeminiIntegrationService` legado)
- `backend/pom.xml`: adicionar `com.google.auth:google-auth-library-oauth2-http`.
- Cliente lê **tudo da config do DB** (project/location/model/credentials), não do env:
  - `GoogleCredentials.fromStream(<JSON da Service Account do DB>).createScoped("https://www.googleapis.com/auth/cloud-platform")`;
    `refreshIfExpired()` + `getAccessToken()` por chamada → header `Authorization: Bearer …`. A SA gera os access
    tokens sozinha (sem consentimento). Trocar a chave no dashboard atualiza a credencial sem restart.
  - `project_id` vem do próprio JSON da SA (ou do campo `vertex_project_id` se preenchido).
  - POST `https://{location}-aiplatform.googleapis.com/v1/projects/{project}/locations/{location}/publishers/google/models/{model}:generateContent`.
  - `contents[].parts[]`: parte de texto (**prePrompt do DB** + título + descrição atual, com instrução de preservar
    `<img>`) + parte `inlineData` com a **imagem capa já reduzida** (ver travas §3).
  - `generationConfig`: `responseMimeType=application/json`, `responseSchema` travando `{title, description}` e
    **`maxOutputTokens`** com teto (trava de resposta para não truncar o JSON).
  - **Imagem:** obter bytes da capa pelo provider de `local-media` por UUID/arquivo (confirmar o método em
    `MediaGateway`/provider durante a implementação) — não o `Long.parseLong` legado.

### 3. Travas anti-payload (concretas)
- **Imagem:** antes de mandar, **reduzir a capa** com **Scrimage** (já no projeto, usado na Fase 2) para no
  máx. ~1024px no maior lado e re-encodar; se passar de um teto de bytes (ex.: ~1,5 MB em base64), reduzir mais ou
  recusar com erro claro. Capa original **não é regravada** — a redução é só para a chamada.
- **Descrição de entrada:** limitar a N chars (ex.: 12 000); se exceder, erro claro (sem cortar no meio de um
  `<img>`).
- **Resposta:** `maxOutputTokens` (acima) bound a descrição gerada.
- Validar tamanhos no controller/serviço e devolver `BusinessException` com mensagem amigável (sem fallback
  silencioso — alinhado à memória *no-defensive-fallbacks*).

### 4. Template padrão (no `pre_prompt` do DB)
- Seedado na migration V4: tom e estrutura do exemplo "Saia de Cetim" (abertura "SEJA BEM-VINDO(A)…", seções
  Diferenciais / Especificações Técnicas / Cuidados / Atenção, palavras-chave SEO no título). Instruções
  explícitas: **preservar `<img>` da descrição**; não inventar medidas (usar as fornecidas); responder **apenas**
  JSON `{title, description}`. Editável depois pela `AiConfigPage`.

### 5. Endpoint stateless por body
- DTOs: `AiGenerateContentRequest { title, description, imageUrl }`,
  `AiGenerateContentResponse { title, description }`.
- `ProductAiController`: `POST /api/products/ai/generate-content` (`@PreAuthorize ADMIN`) → cliente Vertex →
  título+descrição. Modo implícito: descrição vazia = **gerar**; preenchida = **melhorar** (preserva `<img>`).
- Endpoint legado `/products/{id}/ai-descriptions` e `removeBackground`: **não deletar** (memória
  *no-deletion-without-authorization*); ficam órfãos após a migração do dashboard — remoção fica como decisão sua.

## Mudanças — Frontend (dashboard)

- **`AiConfigPage.tsx`**: adicionar campos editáveis — **Chave da Service Account (JSON, textarea secreta)**,
  Project ID, Location, Model, além do prePrompt. Mostrar "credencial salva ✔" em vez do valor; ao salvar vazio,
  não sobrescreve. (Permite girar a chave sem mexer no servidor.)
- **`services/ProductService.ts` `generateDescription`**: reescrever para `POST /products/ai/generate-content`
  com `{ title, description, imageUrl }` — **remover** o create/delete de produto temporário.
- **`ProductForm.tsx` `handleGenerateDescription`** (~251): enviar a `description` atual; **salvar snapshot**
  `{title, description}` antes de aplicar; após aplicar, exibir **"Desfazer IA"** que restaura o snapshot. Spinner
  já existe (`isGeneratingAI`). Capa e imagens da descrição nunca são tocadas (só texto muda).

## Verificação

- **Backend** (`mvn -q -pl backend test`, Java 21; checkstyle/PMD limpos):
  - Cliente Vertex (mock `RestClient`/credenciais): request tem a parte de imagem **reduzida**, prePrompt do DB,
    `responseMimeType=json`, `maxOutputTokens`; parse de `{title, description}`; preserva `<img>` no round-trip.
  - Travas: imagem acima do teto é reduzida/recusada; descrição acima do limite → erro claro.
  - `AiConfigService.saveConfig`: upsert por nome (não duplica "Gemini"); GET não vaza a credencial.
  - DDT do endpoint `/products/ai/generate-content`: 200 + corpo; 401 anônimo; validação de body.
- **Frontend** (`npm run typecheck && npm run lint && npm test` no dashboard):
  - `ProductService.generateDescription` chama o novo endpoint, **sem** produto temporário.
  - `ProductForm`: gerar aplica resultado; **desfazer** restaura; capa/imagens da descrição inalteradas.
  - `AiConfigPage`: salva credencial/project/location/model; não exibe a credencial salva.
- **Manual:** na `AiConfigPage`, colar a credencial Vertex; com produto (capa + "Saia de Cetim" + medidas), clicar
  "Gerar via IA" → título SEO + descrição estruturada; testar melhoria preservando uma `<img>`; "Desfazer IA";
  e simular rotação trocando a credencial pelo dashboard (sem restart).

## A confirmar na implementação (menor)
- Método exato do `MediaGateway`/provider para obter bytes do `local-media` por UUID (confirmar na hora).

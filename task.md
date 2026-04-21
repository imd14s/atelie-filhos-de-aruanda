# 🗺️ Guia de Implementação: Estabilização e Sincronização Pós-Migração

Este documento orienta a finalização da migração para a VPS e a resolução de ambiguidades entre o **Backend (Fonte da Verdade)**, **Dashboard** e **Frontend**.

---

## 🏗️ 1. Infraestrutura e Orquestração (Docker & Traefik)
- [x] **I01: Unificação da Stack**: Docker-compose unificado com DB, MinIO e Backend.
- [x] **I02: Configuração de Rede**: Conexão com a rede externa `traefik-public` para roteamento via domínio.
- [x] **I03: Variáveis de Ambiente**: Arquivo `.env` populado com todas as chaves obrigatórias (JWT, MP, MP Tokens).
- [x] **I04: Estabilização do Startup**: Backend rodando e respondendo (Status 401 provado).

---

## 🔍 2. Auditoria de Ambiguidade (Backend vs Frontend/Dashboard)
**Objetivo:** Garantir que todos os projetos falem a mesma língua da API.

### 🛠️ Correções Imediatas (Divergências Encontradas)
- [x] **A01: Dashboard - Upload de Mídia**:
  - **Divergência:** Dashboard chama `/api/media/upload`, mas Backend espera `POST /api/media`.
  - **Ação:** Atualizar `MediaService.ts`.
- [x] **A02: Frontend - Validação de Cupons**:
  - **Divergência:** Frontend chama `/api/marketing/coupons/validate`, mas Backend espera `/api/catalog/coupons/validations`.
  - **Ação:** Atualizar `marketingService.ts`.
- [ ] **A03: Lógica de Imagem (Cloudinary Clean-up)**:
  - **Divergência:** `imageUtils.ts` ainda procura padrões `/video/upload/`.
  - **Ação:** Substituir por detecção baseada em extensão ou campo `type`.
- [ ] **A04: Sincronização de Tipos (Category)**:
  - **Divergência:** Backend envia UUID no campo `category`, Dashboard espera string (nome?).
  - **Ação:** Alinhamento de interfaces em `types/product.ts`.
- [ ] **A05: Dashboard - Afiliados (Endpoints Inexistentes)**:
  - **Divergência:** Dashboard busca `/dashboard` e `/commissions/summary`, mas Backend só possui `/metrics` e `/profile`.
- [x] **A06: Frontend - Fluxo de Pedidos (Verbos/URLs)**:
  - **Divergência:** Frontend usa `PUT /cancel` e `PUT /delivered`. Backend unificou em `PATCH /status`.
- [ ] **A07: Cloudinary Residual (Frontend)**:
  - **Divergência:** `imageUtils.ts` usa regex `/video/upload/` que não existe no MinIO/S3.
- [x] **A08: Frontend - Frete (Endpoint)**:
  - **Divergência:** Frontend chama `/api/shipping/quote`. Backend usa `/api/shipping/quotes`.
- [x] **A09: Frontend - Checkout (Endpoint)**:
  - **Divergência:** Frontend chama `/api/checkout/process`. Backend usa `/api/checkout`.
- [x] **A10: Frontend - Histórico (Resposta)**:
  - **Divergência:** Backend retorna `Page<HistoryResponse>`, Frontend espera um Array direto.
- [x] **A11: Dashboard - Gestão de Avaliações (Verbos/URLs)**:
  - **Divergência:** Dashboard usa `PUT /approve` e `PUT /reply`. Backend usa `PATCH /status` e `POST /replies`.
- [x] **A12: Frontend - Reset de Senha (Endpoint)**:
  - **Divergência:** Frontend chama `/auth/password-reset/reset`. Backend usa `/auth/password-reset/confirm`.
- [x] **A13: Frontend/Dashboard - Newsletter (Pluralização)**:
  - **Divergência:** Uso inconsistente de `/subscribe` vs `/subscriptions`. Backend exige plural.
- [x] **A14: Dashboard - Cupons (Endpoint de Status)**:
  - **Divergência:** Dashboard tenta `PATCH /coupons/{id}`, Backend exige `/coupons/{id}/status`.
- [x] **A15: Dashboard - Produtos (Toggle Active/Alert)**:
  - **Divergência:** Dashboard usa `POST /toggle-active` e `POST /toggle-alert`. Backend usa `PATCH /active` e `PATCH /alert`.
- [ ] **A16: Dashboard - Produtos (Operações em Massa)**:
  - **Divergência:** Dashboard chama `/bulk-status`. Backend não possui este endpoint.
- [x] **A17: Dashboard - Configurações (Resposta)**:
  - **Divergência:** `AdminConfigController` retorna `Page<SystemConfigResponse>`, Dashboard deve tratar o objeto com `.content`.
- [x] **A18: Dashboard - Moderação de Blog (Respostas)**:
  - **Divergência:** Dashboard usa `PUT /reply`. Backend exige `POST /replies`.
- [x] **A19: Dashboard - Consumo de Listagens (Fiscais/Provedores)**:
  - **Divergência:** Backend retorna `Page`, Dashboard espera Array `[]`. Necessário ler `.content`.
- [x] **A20: Frontend - Avaliações (Endpoint)**:
  - **Divergência:** Frontend chama `POST /reviews`. Backend exige `POST /api/catalog/reviews`.
- [x] **A21: Frontend - Mídias (Upload)**:
  - **Divergência:** Frontend chama `POST /media/upload`. Backend usa `POST /api/media`.
- [ ] **A22: Sincronização de Tipos (ID)**:
  - **Divergência:** Algumas interfaces TS tratam ID como `number`, mas o Backend usa `UUID (string)`.
- [x] **A23: Frontend - Reset de Senha (Confirmação)**:
  - **Divergência:** Frontend chama `/reset`. Backend exige `/confirm`.
- [ ] **A24: Backend - Segurança (CORS)**:
  - **Divergência:** `.env` atual só permite `localhost:3000`. Dashboard (5173) será bloqueado.
- [ ] **A25: Frontend - Verificação (Params)**:
  - **Divergência:** Backend exige e-mail via `@RequestParam`, Frontend envia no Body.
- [ ] **A26: Dashboard - Programa de Criadores (Verbos)**:
  - **Divergência:** Atualização de taxa e cupom usa `PUT`. Backend exige `PATCH`.
- [ ] **A27: Sincronização Global de Verbos (PATCH)**:
  - **Divergência:** Vários controladores de estado (Status, Toggle) no Backend mudaram para `PATCH`, mas os clientes ainda usam `PUT` ou `POST`.
- [ ] **A28: Backend - Proteção de Analytics (Segurança)**:
  - **Divergência:** `AnalyticsController` não restringe acesso a ADMIN. Clientes logados podem ver métricas de faturamento.
- [ ] **A29: Dashboard - Auditoria (X-App-ID)**:
  - **Divergência:** Validar se todas as chamadas enviam o header para correta identificação no log do Backend.
- [ ] **A30: Dashboard - Upload de Imagens**:
  - **Divergência:** Frontend chama `/products/images`. Backend exige `/api/products/{id}/image`.
- [ ] **A31: Dashboard - Gestão de Inventário**:
  - **Divergência:** Garantir que o Dashboard use o UUID da **Variante** nas chamadas de estoque, e não o ID do Produto.
- [ ] **A32: Frontend - Sincronização do Carrinho**:
  - **Divergência:** Frontend envia Array. Backend exige Objeto `{ "items": [] }`.
- [ ] **A33: Dashboard - Contexto de Pedidos**:
  - **Divergência:** Migrar chamadas para `AdminOrderController` para acessar campos de auditoria/fraude.
- [x] **A34: Dashboard - Configurações (Paginação)**:
  - **Divergência:** Backend retorna `Page`. Dashboard espera `Array`.
- [ ] **A35: Dashboard - DTO de Configuração (Campos)**:
  - **Divergência:** Dashboard usa `key/value`. Backend exige `configKey/configValue`.
- [ ] **A36: Dashboard - Consistência de Tenant (Header)**:
  - **Divergência:** Padronizar uso do header `X-Tenant-ID` em rotas de escrita.
- [ ] **A37: Frontend - Flexibilidade de Tenant (Hardcoded)**:
  - **Divergência:** `TENANT_HEADER` fixo como `atelie-aruanda`. Deve ser dinâmico.
- [x] **A38: Dashboard - Integrações Fiscais (Paginação)**:
  - **Divergência:** Backend retorna `Page`. Dashboard espera `Array`.
- [x] **A39: Dashboard - Verbos Fiscais**:
  - **Divergência:** Dashboard não implementa `update` (PUT /{id}), centralizando tudo no POST.
- [x] **A40: Dashboard - Configurações de Frete (Rota Fantasma)**:
  - **Divergência:** Dashboard chama `/settings/shipping`. Rota inexistente no Backend.
- [x] **A41: Dashboard - Sincronização de Verbos (Frete)**:
  - **Divergência:** Método `toggle` deve ser `PATCH`.
- [ ] **A42: Dashboard - Integração de Canais (Rotas)**:
  - **Divergência:** Dashboard chama `/integrations`. Rota inexistente no Backend.
- [x] **A43: Dashboard - Provedores (Paginação)**:
  - **Divergência:** Backend retorna `Page`. Dashboard espera Array.
- [ ] **A44: Dashboard - Gestão Granular de Variantes**:
  - **Divergência:** Backend possui rota `/api/products/{id}/variants`. Dashboard usa apenas o POST de produto completo.
- [ ] **A45: Backend - Erros de SKU (Mensagens)**:
  - **Divergência:** Validar se mensagens de erro de SKU duplicado são amigáveis para o Dashboard.
- [ ] **A46: Dashboard - Suporte a Criadores (Rota Inexistente)**:
  - **Divergência:** Admin não consegue ver/responder mensagens de suporte de afiliados.
- [ ] **A47: Dashboard - CRM (Filtros de Data)**:
  - **Divergência:** Dashboard envia filtros de data não suportados pelo Controller.
- [ ] **A48: Dashboard - Detalhes de Pedido (Visão Admin)**:
  - **Divergência:** Admin usa controlador público. Falta `GET /admin/orders/{id}` para dados sensíveis.
- [ ] **A49: Dashboard - Ações de Pedido (Refund/Label)**:
  - **Divergência:** Dashboard não implementa chamadas de estorno e etiquetas.
- [ ] **A50: Dashboard - Monitoramento de Saúde (Health)**:
  - **Divergência:** Dashboard não monitora a saúde da API.
- [ ] **A51: Backend - Padronização de Response (Health)**:
  - **Divergência:** HealthController retorna texto, deve retornar JSON para o Dashboard.
- [ ] **A52: Dashboard - Moderação de Blog (Rota de Resposta)**:
  - **Divergência:** Dashboard usa `PUT /.../reply`. Backend exige `POST /.../replies`.
- [ ] **A53: Dashboard - Blog (Tipagem de Produto)**:
  - **Divergência:** Garantir tratamento de UUID para `productId` em posts vinculados.
- [ ] **A54: Dashboard - Cadastro de Produto (Payload Raiz)**:
  - **Divergência:** Dashboard não envia `name/price/dims` na raiz. Backend exige.
- [ ] **A55: Dashboard - Variante de Produto (Campo Stock)**:
  - **Divergência:** Dashboard envia `stockQuantity`. Backend exige `stock`.
- [ ] **A56: Dashboard - Variante de Produto (Título vs Nome)**:
  - **Divergência:** Dashboard usa `title`. Backend exige `name`.
- [ ] **A57: Dashboard - Gestão de Usuários (Parâmetros de Busca)**:
  - **Divergência:** Dashboard não envia `role` e `search`. Filtros não funcionam.
- [ ] **A58: Dashboard - Gestão de Usuários (Paginação)**:
  - **Divergência:** Dashboard ignora estrutura de `Page` do Backend.
- [ ] **A59: Dashboard - Configurações Técnicas (URL Webhook)**:
  - **Divergência:** URL de Webhook hardcoded no formulário. Deve vir do Backend.
- [ ] **A60: Dashboard - Tratamento de Erros de Validação**:
  - **Divergência:** Dashboard ignora mapa de `errors` do Backend. Falta feedback nos campos.
- [ ] **A61: Dashboard - Padronização de Mensagens (RFC 7807)**:
  - **Divergência:** Dashboard usa `message`, Backend usa `detail` (RFC 7807).
- [ ] **A62: Dashboard - Auditoria (Filtros Ignorados)**:
  - **Divergência:** Dashboard envia filtros que o Backend não processa.
- [ ] **A63: Dashboard - Auditoria (Visão de Detalhes)**:
  - **Divergência:** Garantir que o campo `details` do Backend tenha estrutura JSON válida.
- [x] **A64: Dashboard - Configurações (Nomenclatura de Payload)**:
  - **Divergência:** GET usa `key/value`, POST exige `configKey/configValue`.
- [ ] **A65: Dashboard - Configurações (Tipagem Dinâmica)**:
  - **Divergência:** Backend espera String, Dashboard pode enviar tipos mistos.
- [ ] **A66: Backend - Carrinho Abandonado (Persistência de Triggers)**:
  - **Divergência:** Backend salva apenas `enabled`, ignorando a lista de `triggers`.
- [ ] **A67: Backend - Marketing (Endpoint de Assinaturas)**:
  - **Divergência:** Dashboard busca `/marketing/signatures`, que não existe no Backend.
- [ ] **A68: Dashboard - Marketing (Padronização de Rotas)**:
  - **Divergência:** Dashboard usa `/marketing`, Backend usa `/api/admin/marketing`.
- [x] **A72: Frontend Loja - Mídia (Rota de Upload)**:
  - **Divergência:** Frontend tenta `POST /media/upload`. Backend usa `POST /media`.
- [ ] **A73: Frontend Loja - Reviews (Rota de Busca)**:
  - **Divergência:** Frontend usa `/catalog/reviews/product`. Backend usa `/api/catalog/reviews/product`.
- [ ] **A74: Frontend Loja - Reviews (Rota de Criação)**:
  - **Divergência:** Frontend usa `POST /reviews`. Backend usa `POST /catalog/reviews`.
- [x] **A75: Frontend Loja - Checkout (Sincronização de Rota)**:
  - **Divergência:** Frontend usa `/checkout/process`. Backend usa `/api/checkout`.
- [x] **A76: Frontend Loja - Frete (Pluralização de Endpoint)**:
  - **Divergência:** Frontend usa `/shipping/quote`. Backend usa `/api/shipping/quotes`.
- [x] **A77: Frontend Loja - Histórico (Desserialização de Página)**:
  - **Divergência:** Frontend ignora estrutura de `Page`. Tenta map direto em `response.data`.
- [x] **A78: Frontend Loja - Perfil (Rota de Identidade)**:
  - **Divergência:** Frontend tenta `GET /auth/me`. Backend usa `/api/users/profile`.
- [x] **A79: Backend - Perfil (Campo Newsletter)**:
  - **Divergência:** `UserProfileResponse` omite `subscribedNewsletter`. Estado perdido no refresh.
- [ ] **A80: Frontend Loja - Segurança (Intercepção de Token)**:
  - **Divergência:** Possível race condition no `api.ts` ao ler token antes da inicialização.
- [ ] **A81: Backend - Affiliate (Corpo da Validação)**:
  - **Divergência:** Backend retorna corpo vazio. Frontend espera `{ valid, affiliate }`.
- [ ] **A82: Frontend Loja - Affiliate (Tratamento de Erro)**:
  - **Divergência:** Frontend não distingue erro de rede de cupom inexistente.
- [x] **A83: Frontend Loja - Blog (Desserialização de Comentários)**:
  - **Divergência:** Backend retorna `Page`. Frontend espera array direto.
- [x] **A84: Frontend Loja - Blog (Ordenação de Posts)**:
  - **Divergência:** Frontend não envia parâmetro `sort`. Backend pode usar ordem padrão (ID).
- [x] **A85: Backend - Analytics (Vazamento de Faturamento - CRÍTICO)**:
  - **Divergência:** As rotas `GET /api/analytics/*` (dashboard, funnel, etc.) não exigem `ROLE_ADMIN` no `SecurityConfig`. Qualquer cliente autenticado (`ROLE_CUSTOMER`) consegue ler o faturamento da loja.

### 🧪 Auditoria de Testes (DDT)
- [ ] **T01: Validação de Contratos**: Rodar testes de integração no Backend para garantir que os endpoints RESTful estão expondo os campos corretos.
- [ ] **T02: Correção de Mocks**: Garantir que os testes de frontend/dashboard não usem mocks baseados em contratos antigos.

---

## 🧹 3. Limpeza Técnica Final
- [x] **L01: Remoção de logs**: Limpeza de `System.out` e `console.log`.
- [x] **L02: Depreciação de Cloudinary**: Remoção completa de dependências no `pom.xml`.

---

## 📊 4. Próximos Passos
1. Executar correções de desalinhamento (A01, A02, A03).
2. Investigar outros serviços (Order, User, Analytics).
3. Validar build final com `pre-push.sh`.

# 🗺️ MASTER AI INDEX - Ateliê Filhos de Aruanda

## 🧭 Visão Geral
Este é o ponto de entrada único e a bússola para o desenvolvimento deste software. Toda e qualquer alteração deve respeitar os mapas de contexto definidos abaixo.

## 🛑 Regras de Engajamento
1. **Hierarquia de Verdade:** Respeite a ordem: Banco de Dados → Testes Backend → Backend → Testes Frontend → Frontend. Veja [HIERARQUIA_PROJETO.md](file:///home/imdias/workspace/AtelieFilhosDeAruanda-/docs/HIERARQUIA_PROJETO.md).
2. **Zero Suposição:** Consulte os mapas específicos antes de propor mudanças estruturais.
3. **Modularidade:** Cada área (Frontend, Dashboard, Backend) é autossuficiente em sua documentação.
4. **Padrão PT-BR:** Toda comunicação e documentação deve ser em Português do Brasil.
5. **Build Guard:** Respeite rigorosamente o script `pre-push.sh` e as validações de arquitetura.
6. **Padrão RESTful:** Toda API deve seguir as normas RESTful (POST para criação, PUT para atualização total, PATCH para parcial).
7. **DTOs Obrigatórios:** Toda entrada e saída da camada `api` deve usar DTOs específicos localizados em `com.atelie.ecommerce.application.dto.*`. Isso garante que as camadas internas (`application`, `infrastructure`) possam referenciá-los sem violar as regras de dependência do Clean Architecture. O **MapStruct** é a ferramenta padrão para conversão.
8. **Integridade de Mídia:** O sistema garante atomicidade e unicidade de capa (isCover) por variante via flush manual no ProductService.
9. **Arquitetura Protegida:** O **ArchUnit** valida as camadas e impede o vazamento de classes de infraestrutura na API.

## 📌 Branch de Referência Estável
A branch **`aruanda_versão_0.2`** (último commit `abf595357`) é a **última versão comprovadamente estável** do projeto e deve ser consultada quando funcionalidades atuais regredirem. Em particular, ela contém o **fluxo Google Login funcional** (popup OAuth + endpoint `POST /auth/google`), antes da migração para GSI/FedCM que introduziu regressão de origin. Ver detalhes em `docs/MEMORIA.md` na seção "ATUALIZAÇÃO CRÍTICA — Google Login NÃO funciona".

- Inspecionar: `git show aruanda_versão_0.2:<caminho>`
- Listar arquivos: `git ls-tree -r aruanda_versão_0.2 -- <pasta>`
- Estrutura difere: v0.2 usa `frontend/` no lugar de `store/`

## 🗺️ Mapas de Contexto
Identifique a área de atuação e leia o respective mapa:

- [⚙️ Backend (Java / Spring Boot)](file:///home/imdias/workspace/AtelieFilhosDeAruanda-/docs/MAP_BACKEND.md)
  - Lógica central, Clean Architecture, APIs e Banco de Dados.
- [🎨 Store (React / Vite)](file:///home/imdias/workspace/AtelieFilhosDeAruanda-/docs/MAP_STORE.md)
  - E-commerce do cliente, UI/UX e validações de interface.
- [📊 Dashboard (React / Vite)](file:///home/imdias/workspace/AtelieFilhosDeAruanda-/docs/MAP_DASHBOARD.md)
  - Painel de gestão, RBAC e métricas.
- [🗄️ Database Schema](file:///home/imdias/workspace/AtelieFilhosDeAruanda-/docs/MAP_SCHEMA.md)
  - Dicionário de dados e relacionamentos.
- [🏛️ Hierarquia do Projeto](file:///home/imdias/workspace/AtelieFilhosDeAruanda-/docs/HIERARQUIA_PROJETO.md)
  - Fonte de verdade: Banco de Dados → Testes Backend → Backend → Testes Frontend → Frontend
- [🛡️ Quality Assurance (MAP_SPEC.md)](file:///home/imdias/workspace/AtelieFilhosDeAruanda-/docs/MAP_SPEC.md)
  - Estratégia de testes DDT e catálogo microscópico por domínio.

- [Memoria (MEMORIA.md)](file:///home/imdias/workspace/AtelieFilhosDeAruanda-/docs/MEMORIA.md.)
  - Erros persistentes e aprendizados do projeto.

## Padrão de Código
  - Todo codigo devem ser escritos em inglês 
  - Usando o padrão camelCase para renomear variáveis e funções.
  - Nunca deve usar apenas uma letra para renomear, sempre um use nomes descritivos.
   - Sempre comentar cada função explicando o que ela faz oque ela espera e oque ele retorna.
   - Sempre que for criar um novo elemento nos projetos Store e Dashboard leia ./agents/skills/ui-ux.md e siga as regras de ui-ux.
   - **FLUXO TDD - Testes Primeiro:** Antes de implementar qualquer funcionalidade, leia ./agents/skills/ddt.md. Os testes são escritos ANTES da implementação e IRÃO FALHAR até que a lógica seja implementada:

     1. Escrever teste conforme especificação (MAP_SPEC.md)
     2. Executar o teste → DEVE FALHAR (lógica não implementada)
     3. Implementar a lógica de negócio
     4. Executar o teste → DEVE PASSAR
     5. Refatorar se necessário
   - Ao final sempre execulte ./pre-push.sh para garantir que tudo esta correto.

## 🧪 Camadas de Teste do Frontend (Loja e Dashboard)

Cada camada tem propósito distinto. **Não misture.** Detalhe em `./.agents/workflows/pre.md`.

| Camada | Tecnologia | Localização | Backend? | Foco |
|---|---|---|---|---|
| **Unit** | Jest + Testing Library | `src/**/*.test.tsx` | Não (`jest.mock`) | Lógica de componente isolada |
| **Integration** | MSW (Mock Service Worker) | `src/**/*.integration.test.tsx` (futuro) | Não (handlers HTTP) | Contrato API ↔ frontend |
| **E2E** | Playwright | `tests-e2e/*.spec.ts` | **Sim** (Spring Boot real) | Jornada de usuário, segurança, RBAC |

**Camada E2E (Playwright)** é a fonte de verdade para validação de segurança end-to-end:
- Testa aplicação inteira em browser real contra backend rodando em `localhost:8080`.
- Login real (sem mocks) via `tests-e2e/auth-helpers.ts`.
- Cobre: SQL injection, XSS, RBAC entre roles, isolamento de tenant, falhas de autenticação, CSRF.
- Padrão DDT obrigatório: matriz tipada com `scenarioId`, `description`, `securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL'`.

## Especificações Globais (docs/spec/)

### 🎯 Creator Program (Criadores de Conteúdo)
- **Arquivo:** `spec/creator-program.md`
- **Domínio:** Affiliate / Marketing
- **Descrição:** Programa de afiliados com gestão de criadores, cupons únicos e comissões

### 💳 Checkout & Payment
- **Arquivo:** `spec/checkout-payment.md`
- **Domínio:** Sales / Payment
- **Descrição:** Checkout unificado, processamento de pagamentos (PIX, cartão), gestão de cartões salvos

### 🧾 Fiscal & Invoice
- **Arquivo:** `spec/fiscal-invoice.md`
- **Domínio:** Fiscal
- **Descrição:** Emissão de notas fiscais, gestão de integrações fiscais (Tiny, Bling, ENotas)

### 🔗 Webhooks
- **Arquivo:** `spec/webhooks.md`
- **Domínio:** Infrastructure / Payment
- **Descrição:** Processamento de webhooks Mercado Pago (pagamentos e assinaturas) com validação HMAC

### 🔄 Subscriptions
- **Arquivo:** `spec/subscriptions.md`
- **Domínio:** Subscription
- **Descrição:** Gestão de assinaturas recorrentes, planos, cupons e personalização

### 📦 Inventory & Stock
- **Arquivo:** `spec/inventory-stock.md`
- **Domínio:** Inventory
- **Descrição:** Gestão de estoque, movimentos, ajustes e alertas de estoque baixo

### 🛡️ Admin & RBAC
- **Arquivo:** `spec/admin-rbac.md`
- **Domínio:** Admin / Security
- **Descrição:** Gestão de usuários administrativos, RBAC, feature flags e auditoria

### 📧 Marketing & Email
- **Arquivo:** `spec/marketing-email.md`
- **Domínio:** Marketing
- **Descrição:** Newsletter, campanhas, automações, favoritos, perguntas e métricas de marketing

### 🖼️ Media & Gallery
- **Arquivo:** `spec/media-gallery.md`
- **Domínio:** Media
- **Descrição:** Upload, gestão e CDN de imagens e vídeos

### 📊 Analytics & Dashboard
- **Arquivo:** `spec/analytics.md`
- **Domínio:** Analytics
- **Descrição:** Métricas, dashboards, funil de conversão e rastreamento de eventos

### 📞 CRM & Contact
- **Arquivo:** `spec/crm-contact.md`
- **Domínio:** CRM
- **Descrição:** Formulário de contato, mensagens e suporte ao cliente

### ⚙️ Settings & Configuration
- **Arquivo:** `spec/settings.md`
- **Domínio:** Configuration
- **Descrição:** Configurações de pagamento, provedores, IA, feature flags

### 🏥 Health & System
- **Arquivo:** `spec/health.md`
- **Domínio:** Infrastructure
- **Descrição:** Healthcheck, cache, cleanup e validação de documentos

### 🛒 Google Shopping Feed
- **Domínio:** Catalog / Marketing
- **Descrição:** Feed XML RSS 2.0 para listagens gratuitas no Google Shopping. Endpoint `GET /api/products/feed/google-shopping`, 1 item por variante ativa, cache 1h, Jsoup para limpeza de HTML, XMLStreamWriter para geração segura.

---

## Especificações Backend (backend/docs/)

> ⚠️ **Nota:** Estas especificações estão sendo migradas para `docs/spec/` para manter consistência global. Os arquivos abaixo permanecem para referência técnica.
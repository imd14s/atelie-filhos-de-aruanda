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
- [🎯 Padrões de UI/UX (SKILL.md)](.claude/skills/ui-ux-engineering/SKILL.md)
  - Regras obrigatórias de mobile-first, toque, formulários, acessibilidade, estados de feedback e performance para Loja e Dashboard.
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
   - Sempre que for criar um novo elemento nos projetos Store e Dashboard leia `.claude/skills/ui-ux-engineering/SKILL.md` e siga as regras de UI/UX.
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
- Testa aplicação inteira em browser real contra backend rodando em `localhost:8000`.
- Login real (sem mocks) via `tests-e2e/auth-helpers.ts`.
- Cobre: SQL injection, XSS, RBAC entre roles, isolamento de tenant, falhas de autenticação, CSRF.
- Padrão DDT obrigatório: matriz tipada com `scenarioId`, `description`, `securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL'`.

## Especificações Globais (docs/spec/)

### 🔐 Auth & User Profile
- **Arquivo:** `spec/auth-user.md`
- **Domínio:** Auth / Customer
- **Descrição:** Autenticação (login, Google OAuth, registro, password reset), perfil, endereços, cartões salvos, favoritos e histórico

### 🛡️ Admin & RBAC
- **Arquivo:** `spec/admin-rbac.md`
- **Domínio:** Admin / Security
- **Descrição:** Gestão de usuários administrativos, RBAC, feature flags, auditoria, cache e tenants

### 📊 Analytics & Dashboard
- **Arquivo:** `spec/analytics.md`
- **Domínio:** Analytics
- **Descrição:** Métricas, dashboards, funil de conversão e rastreamento de eventos

### 🎯 Affiliate Program
- **Arquivo:** `spec/affiliate-program.md`
- **Domínio:** Affiliate / Marketing
- **Descrição:** Programa de afiliados com gestão de criadores, cupons únicos, comissões e pagamentos

### 📝 Blog & Content
- **Arquivo:** `spec/blog.md`
- **Domínio:** Content / Marketing
- **Descrição:** Blog posts, categorias, comentários (moderação), AI content generation e video embedding

### 🛒 Cart Management
- **Arquivo:** `spec/cart.md`
- **Domínio:** Sales / Cart
- **Descrição:** Carrinho de compras server-side, sincronia com localStorage, migração de carrinho anônimo

### 📦 Catalog (Produtos)
- **Arquivo:** `spec/catalog.md`
- **Domínio:** Catalog / Products
- **Descrição:** Produtos, variantes, categorias, avaliações, AI content, Google Shopping Feed e busca

### 🏠 Home Highlights (Destaques da Home)
- **Arquivo:** `spec/home-highlights.md`
- **Domínio:** Catalog / Merchandising
- **Descrição:** Curadoria do carrossel "Destaques do Ateliê" da vitrine — variantes marcadas como destaque, ordem de exibição e painel administrativo de seleção

### 🎁 Promoções da Home
- **Arquivo:** `spec/promotions.md`
- **Domínio:** Marketing / Merchandising
- **Descrição:** Carrosséis nomeados abaixo de "Destaques do Ateliê": criação pelo nome no painel, slug estável, curadoria por variante com arraste, ordem dos carrosséis e páginas públicas em grade `/destaques` e `/promocao/{slug}`
- **Documentações técnicas:** `backend/docs/promotions.md`, `dashboard/docs/promotions.md`, `store/docs/promotions.md`

### 🖼️ Outdoor da Loja
- **Arquivo:** `spec/outdoor.md`
- **Domínio:** Marketing / Merchandising
- **Descrição:** Carrossel promocional acima do Hero da Home: banners desktop/mobile, destino para variante ou URL aberto na mesma aba, recorte no painel e upload sem logo
- **Documentações técnicas:** `backend/docs/outdoor.md`, `dashboard/docs/outdoor.md`, `store/docs/outdoor.md`

### 📱 Menu Mobile da Loja
- **Arquivo:** `spec/mobile-menu.md`
- **Domínio:** UI / Navegação
- **Descrição:** Abertura pelo hambúrguer e fechamento por botão “X”, link ou arraste horizontal para a esquerda, sem trocar de rota

### 🔵 Indicadores de Paginação em Bolhas
- **Arquivo:** `spec/ui-pagination-dots.md`
- **Domínio:** UI / Store (padrão transversal)
- **Descrição:** Padrão obrigatório de posição em carrosséis e galerias — bolhas clicáveis substituem contadores "1 / N", com componente único `PaginationDots` na Store

### 🚀 Entrega de Assets e Cache da Store
- **Arquivo:** `spec/frontend-asset-cache.md`
- **Domínio:** Store / Infraestrutura
- **Descrição:** Regras de cache do HTML e dos chunks com hash, navegação do Service Worker em `NetworkFirst` e recuperação automática de chunk antigo após deploy

### 💳 Checkout & Payment
- **Arquivo:** `spec/checkout-payment.md`
- **Domínio:** Sales / Payment
- **Descrição:** Checkout unificado, processamento de pagamentos (PIX, cartão), gestão de cartões salvos

### 📞 CRM & Contact
- **Arquivo:** `spec/crm-contact.md`
- **Domínio:** CRM
- **Descrição:** Formulário de contato, mensagens e suporte ao cliente

### 🧾 Fiscal & Invoice
- **Arquivo:** `spec/fiscal-invoice.md`
- **Domínio:** Fiscal
- **Descrição:** Emissão de NF-e (modelo 55) direto na Sefaz com certificado A1 — automática ou manual, a partir de pedidos e vendas manuais

### 🏢 Dados da Empresa (cadastro único)
- **Arquivo:** `spec/company-profile.md`
- **Domínio:** Company
- **Descrição:** Razão social, CNPJ, IE, endereço, contato, site, logo e redes digitados uma vez em Configurações › Empresa e usados por frete, NF-e, e-mails, loja/SEO, feed do Google Shopping, prompts de IA e validação de links de mídia

### 🏥 Health & System
- **Arquivo:** `spec/health.md`
- **Domínio:** Infrastructure
- **Descrição:** Healthcheck, cache, cleanup e validação de documentos

### 📦 Inventory & Stock
- **Arquivo:** `spec/inventory-stock.md`
- **Domínio:** Inventory
- **Descrição:** Gestão de estoque, movimentos, ajustes, itens avulsos de produção e alertas de estoque baixo

### 💰 Financeiro, Estoque, Precificação, Canais de Venda e Insumos
- **Arquivo:** `spec/finance.md`
- **Domínio:** Finance / Operations
- **Descrição:** Vendas manuais, despesas, VGV somado aos pedidos pagos do site, lucro real (preço − custo − taxas) e margem realizada, custo dos produtos do catálogo (produção ou revenda) com histórico, resultado, estoque híbrido, fichas de precificação com custo de produção, taxas da empresa, canais de venda e insumos em uma página com abas
- **Docs específicas:** `backend/docs/finance.md`, `dashboard/docs/finance.md`

### 📧 Marketing & Email
- **Arquivo:** `spec/marketing-email.md`
- **Domínio:** Marketing
- **Descrição:** Newsletter, campanhas, automações, cupons, favoritos, perguntas, abandoned cart e métricas

### 🎟️ Faixa de Cupom da Loja + Limite Total Ilimitado
- **Arquivo:** `spec/coupon-strip.md`
- **Domínio:** Marketing / Merchandising
- **Descrição:** Curadoria da faixa de cupom exibida no topo da vitrine — liga/desliga, escolha de 1 cupom pelo admin (clique ou drag & drop) e cupom com limite total de usos ilimitado

### 🖼️ Media & Gallery
- **Arquivo:** `spec/media-gallery.md`
- **Domínio:** Media
- **Descrição:** Upload, gestão e CDN de imagens e vídeos, local media serving

### 📋 Orders Management
- **Arquivo:** `spec/orders.md`
- **Domínio:** Sales / Orders
- **Descrição:** Ciclo de vida do pedido, status transitions, checkout, refunds, labels e logística reversa

### 🌐 SEO & Structured Data
- **Arquivo:** `spec/seo.md`
- **Domínio:** SEO / Marketing
- **Descrição:** Meta tags, JSON-LD, Google Shopping Feed, discovery files SSR (sitemap.xml, robots.txt, llms.txt), PWA manifest.json, GA4, cookie consent LGPD, Web Vitals

### ⚙️ Settings & Configuration
- **Arquivo:** `spec/settings.md`
- **Domínio:** Configuration
- **Descrição:** Configurações de pagamento, provedores, IA, feature flags, staff notifications

### 🚚 Shipping
- **Arquivo:** `spec/shipping.md`
- **Domínio:** Shipping / Logistics
- **Descrição:** Cotações multi-provedor (Melhor Envio, J3Flex), Service Engine, regras de frete grátis

### 🔄 Subscriptions
- **Arquivo:** `spec/subscriptions.md`
- **Domínio:** Subscription
- **Descrição:** Gestão de assinaturas recorrentes, planos, templates, cupons e personalização

### 🔗 Webhooks
- **Arquivo:** `spec/webhooks.md`
- **Domínio:** Infrastructure / Payment
- **Descrição:** Processamento de webhooks Mercado Pago (pagamentos e assinaturas) com validação HMAC

### 📢 Google AdSense
- **Arquivo:** `spec/google-adsense.md`
- **Domínio:** Monetization
- **Descrição:** Integração de anúncios Google AdSense no blog, boas práticas de UX e aprovação

---

## Especificações Backend (backend/docs/)

> ⚠️ **Nota:** Estas especificações estão sendo migradas para `docs/spec/` para manter consistência global. Os arquivos abaixo permanecem para referência técnica.
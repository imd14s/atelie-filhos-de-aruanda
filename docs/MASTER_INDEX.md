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

## 🗺️ Mapas de Contexto
Identifique a área de atuação e leia o respective mapa:

- [⚙️ Backend (Java / Spring Boot)](file:///home/imdias/workspace/AtelieFilhosDeAruanda-/docs/MAP_BACKEND.md)
  - Lógica central, Clean Architecture, APIs e Banco de Dados.
- [🎨 Frontend Loja (React / Vite)](file:///home/imdias/workspace/AtelieFilhosDeAruanda-/docs/MAP_FRONTEND.md)
  - E-commerce do cliente, UI/UX e validações de interface.
- [📊 Dashboard Admin (React / Vite)](file:///home/imdias/workspace/AtelieFilhosDeAruanda-/docs/MAP_DASHBOARD.md)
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
   - Sempre que for criar um novo elemento nos projetos Frontend Loja e Dashboard Admin leia ./agents/skills/ui-ux/ui-ux.md e siga as regras de ui-ux.
   - **FLUXO TDD - Testes Primeiro:** Antes de implementar qualquer funcionalidade, leia ./agents/skills/data-driven-testing/ddt.md. Os testes são escritos ANTES da implementação e IRÃO FALHAR até que a lógica seja implementada:
     1. Escrever teste conforme especificação (MAP_SPEC.md)
     2. Executar o teste → DEVE FALHAR (lógica não implementada)
     3. Implementar a lógica de negócio
     4. Executar o teste → DEVE PASSAR
     5. Refatorar se necessário
   - Ao final sempre execulte ./pre-push.sh para garantir que tudo esta correto.

## Especificações Backend (spec/backend/)

### 💳 Payment Gateway (Mercado Pago)
- **Arquivo:** `spec/backend/payment-gateway.md`
- **Domínio:** Payment
- **Descrição:** Integração com Mercado Pago para processamento de pagamentos (cartão e PIX)

### 🔐 Auth Controller (Autenticação)
- **Arquivo:** `spec/backend/auth-controller.md`
- **Domínio:** Auth
- **Descrição:** API REST para autenticação, registro e OAuth Google

### 📍 User Address Controller (Endereços)
- **Arquivo:** `spec/backend/user-address-controller.md`
- **Domínio:** Customer
- **Descrição:** API REST para gestão de endereços de entrega

### 📊 Analytics Service (Análises)
- **Arquivo:** `spec/backend/analytics-service.md`
- **Domínio:** Analytics
- **Descrição:** Serviço de métricas e análises para dashboards administrativos

### 🛍️ Product Service (Produtos)
- **Arquivo:** `spec/backend/product-service.md`
- **Domínio:** Catalog
- **Descrição:** Serviço de gestão de produtos, variantes, imagens e estoque

### 📦 Cart Controller (Carrinho)
- **Arquivo:** `spec/backend/cart-controller.md`
- **Domínio:** Cart
- **Descrição:** API REST para gestão do carrinho de compras

### 🏷️ Coupon Controller (Cupons)
- **Arquivo:** `spec/backend/coupon-controller.md`
- **Domínio:** Marketing
- **Descrição:** API REST para validação e listagem de cupons de desconto

### 📧 Newsletter Controller (Newsletter)
- **Arquivo:** `spec/backend/newsletter-controller.md`
- **Domínio:** Marketing
- **Descrição:** API REST para gestão de assinantes de newsletter

### ⭐ Review Controller (Avaliações)
- **Arquivo:** `spec/backend/review-controller.md`
- **Domínio:** Catalog
- **Descrição:** API REST para gestão de avaliações de produtos

### 📂 Category Controller (Categorias)
- **Arquivo:** `spec/backend/category-controller.md`
- **Domínio:** Catalog
- **Descrição:** API REST para gestão de categorias de produtos

### 📝 Blog Controller (Blog)
- **Arquivo:** `spec/backend/blog-controller.md`
- **Domínio:** Content
- **Descrição:** API REST pública para artigos do blog

### 📅 Subscription Plan Controller (Planos)
- **Arquivo:** `spec/backend/subscription-plan-controller.md`
- **Domínio:** Subscription
- **Descrição:** API REST para gestão de planos de assinatura

### 👤 User Subscription Controller (Assinaturas)
- **Arquivo:** `spec/backend/user-subscription-controller.md`
- **Domínio:** Subscription
- **Descrição:** API REST para gestão de assinaturas do usuário

### ❤️ Product Favorite Controller (Favoritos)
- **Arquivo:** `spec/backend/product-favorite-controller.md`
- **Domínio:** Marketing
- **Descrição:** API REST para gestão de produtos favoritos

### ❓ Product Question Controller (Perguntas)
- **Arquivo:** `spec/backend/product-question-controller.md`
- **Domínio:** Marketing
- **Descrição:** API REST para gestão de perguntas sobre produtos

### 🛒 Abandoned Cart Controller (Carrinho Abandonado)
- **Arquivo:** `spec/backend/abandoned-cart-controller.md`
- **Domínio:** Marketing
- **Descrição:** API REST para configuração de recuperação de carrinhos

### 📣 Email Campaign Controller (Campanhas)
- **Arquivo:** `spec/backend/email-campaign-controller.md`
- **Domínio:** Marketing
- **Descrição:** API REST para gestão de campanhas de e-mail marketing

### 🎯 Creator Program (Criadores de Conteúdo)
- **Arquivo:** `spec/creator-program.md`
- **Domínio:** Creator / Marketing
- **Descrição:** Programa de afiliados com gestão de creators, cupons únicos e comissões
- **Backend:** `./backend/docs/creator-domain.md`
- **Dashboard Admin:** `./dashboard-admin/docs/creator-management.md`
- **Frontend Loja:** `./frontend/docs/creator-dashboard.md`
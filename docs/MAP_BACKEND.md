# ⚙️ MAPA DE CONTEXTO: Backend (Java / Spring Boot)

## 📖 1. Visão Geral
O **Backend** do Ateliê Filhos de Aruanda é o motor de processamento e o garantidor da integridade de dados do ecossistema. Desenvolvido em Java com Spring Boot, ele segue rigorosamente os princípios da **Clean Architecture**.

### 🛠️ Tech Stack
- **Linguagem**: Java 21 (uso intensivo de Records para DTOs).
- **Framework**: Spring Boot 3.x (Web, Security, Data JPA).
- **Persistência**: PostgreSQL / MySQL (Hibernate/JPA).
- **Mapeamento**: MapStruct (conversão entre Domain e DTO/Entity).
- **Segurança**: Spring Security + JWT + BCrypt.
- **Assincronismo**: Spring Events + TaskScheduler (Arquitetura Zero-Polling).
- **Validação**: ArchUnit (Integridade da Arquitetura).
- **XML Generation**: javax.xml.stream.XMLStreamWriter (feed Google Shopping).
- **HTML Stripping**: Jsoup 1.17.2 (Safelist.none() para limpar descrições de variantes).

---

## 🏗️ 2. Arquitetura de Camadas (Clean Architecture)

O sistema é dividido em 4 camadas fundamentais, garantindo que a lógica de negócio (`Domain`) seja independente de frameworks e ferramentas externas.

| Camada | Responsabilidade | Depende de... |
|--------|------------------|---------------|
| **API** | Controladores RESTFUL, DTOs de entrada/saída e filtros de segurança. | Application, Domain |
| **Application** | Casos de Uso (Service Interface e Impl), gerenciamento de transações. | Domain |
| **Domain** | Modelos de negócio, Records, Exceções de domínio e Portas (Gateways). | (Ninguém) |
| **Infrastructure** | Persistência (Repositories), Integrações Externas e Mappers JPA. | Domain |

> [!IMPORTANT]
> **Build Guard**: O script `./pre-push.sh` valida a compilação e as regras do ArchUnit. O build falha se houver vazamento de classes de `infrastructure` em `domain` ou `api`.

---

## 🗄️ 3. Database Schema (Dicionário de Dados)

### 🗺️ Diagrama ER (Simplificado)
```mermaid
erDiagram
CUSTOMER ||--o{ ORDER : places
ORDER ||--|{ ORDER_ITEM : contains
ORDER_ITEM }|--|| PRODUCT_VARIANT : refers
PRODUCT ||--|{ PRODUCT_VARIANT : has
PRODUCT ||--o{ PRODUCT_MEDIA : includes
CATEGORY ||--o{ PRODUCT : categorizes
```

### 📒 Entidades Core

| Entidade | Propósito | Campos Chave |
|----------|-----------|--------------|
| **User** | Autenticação e RBAC. | `id` (UUID), `email`, `password`, `role`. |
| **Product** | Catálogo de itens vendáveis. | `id` (UUID), `name`, `price`, `categoryId`, `active`. |
| **Order** | Registro de transação comercial. | `id` (UUID), `status`, `totalAmount`, `paymentIdExternal`. |
| **Payment** | Integração com gateway financeiro. | `id` (UUID), `method`, `status`, `orderId`. |

> [!IMPORTANT]
> **Padronização de IDs**: Todas as entidades do sistema utilizam obrigatoriamente o campo `id` do tipo `UUID` como chave primária. Identificadores legados (ex: `userId`, `productId`) foram unificados para manter a consistência em toda a Clean Architecture.

---

## 🔌 4. Catálogo de APIs (RESTful)

O backend expõe endpoints agrupados por domínios de negócio.

### 🔐 Autenticação (`/api/auth`)
| Método | Rota | Descrição | Auth |
|--------|------|-----------|------|
| POST | `/api/auth/register` | Registra novo usuário. | ❌ |
| POST | `/api/auth/verify` | Verifica código de confirmação. | ❌ |
| POST | `/api/auth/validate-code` | Valida código de verificação. | ❌ |
| POST | `/api/auth/login` | Login com email/senha. | ❌ |
| POST | `/api/auth/sessions/google` | Login com Google. | ❌ |
| GET | `/api/auth/me` | Retorna perfil do usuário logado. | ✅ |
| POST | `/api/auth/logout` | Logout. | ✅ |

### 🛍️ Vendas & Pedidos (`/api/orders`, `/api/checkout`)
| Método | Rota | Descrição | Auth |
|--------|------|-----------|------|
| POST | `/api/checkout` | Cria pedido e inicia pagamento. | ✅ |
| POST | `/api/orders` | Cria novo pedido. | ✅ |
| GET | `/api/orders` | Lista todos pedidos (ADMIN). | ✅ ADMIN |
| GET | `/api/orders/me` | Lista meus pedidos. | ✅ |
| GET | `/api/orders/{id}` | Detalhes de um pedido. | ✅ |
| PATCH | `/api/orders/{id}/status` | Atualiza status do pedido. | ✅ |
| POST | `/api/orders/{id}/reverse-logistics` | Cria etiqueta de devolução. | ✅ ADMIN |
| POST | `/api/orders/webhook/mercadopago` | Webhook de pagamento. | ❌ |

### 🎨 Catálogo (`/api/products`, `/api/categories`)
| Método | Rota | Descrição | Auth |
|--------|------|-----------|------|
| GET | `/api/products` | Lista produtos (com filtros). | ❌ |
| GET | `/api/products/{id}` | Detalhes do produto. | ❌ |
| GET | `/api/products/feed/google-shopping` | Feed XML RSS 2.0 para Google Shopping. | ❌ |
| POST | `/api/products` | Cria produto. | ✅ ADMIN/EMPLOYEE |
| PUT | `/api/products/{id}` | Atualiza produto. | ✅ ADMIN/EMPLOYEE |
| DELETE | `/api/products/{id}` | Remove produto. | ✅ ADMIN/EMPLOYEE |
| PATCH | `/api/products/{id}` | Atualização parcial. | ✅ ADMIN/EMPLOYEE |
| PATCH | `/api/products/{id}/active` | Ativa/desativa produto. | ✅ ADMIN/EMPLOYEE |
| POST | `/api/products/{id}/variants` | Cria variação de produto. | ✅ ADMIN/EMPLOYEE |
| GET | `/api/products/{id}/variants` | Lista variações. | ❌ |
| POST | `/api/products/images` | Upload de imagem. | ✅ ADMIN/EMPLOYEE |
| GET | `/api/categories` | Lista categorias. | ❌ |
| POST | `/api/categories` | Cria categoria. | ✅ ADMIN |
| PUT | `/api/categories/{id}` | Atualiza categoria. | ✅ ADMIN |
| DELETE | `/api/categories/{id}` | Remove categoria. | ✅ ADMIN |

### 🛒 Carrinho (`/api/cart`)
| Método | Rota | Descrição | Auth |
|--------|------|-----------|------|
| GET | `/api/cart` | Recupera carrinho. | ✅ |
| PUT | `/api/cart` | Sincroniza carrinho. | ✅ |
| DELETE | `/api/cart` | Limpa carrinho. | ✅ |

### 🚚 Frete (`/api/shipping`)
| Método | Rota | Descrição | Auth |
|--------|------|-----------|------|
| POST | `/api/shipping/quotes` | Calcula frete por CEP. | ❌ |

### 📦 Estoque (`/api/inventory`)
| Método | Rota | Descrição | Auth |
|--------|------|-----------|------|
| GET | `/api/inventory/{variantId}` | Consulta saldo. | ✅ ADMIN |
| POST | `/api/inventory/{variantId}` | Ajusta estoque. | ✅ ADMIN |

### 💰 Financeiro & Operação (`/api/admin/finance`)
| Método | Rota | Descrição | Auth |
|--------|------|-----------|------|
| GET | `/api/admin/finance/summary?period=7d\|30d\|90d` | Resumo consolidado (VGV, lucro, despesas, resultado, canais). | ✅ ADMIN |
| GET/POST | `/api/admin/finance/sales` | Lista e registra vendas manuais. | ✅ ADMIN |
| PUT/DELETE | `/api/admin/finance/sales/{id}` | Edita/exclui venda e reconcilia estoque. | ✅ ADMIN |
| GET/POST | `/api/admin/finance/expenses` | Lista e registra despesas. | ✅ ADMIN |
| PUT/DELETE | `/api/admin/finance/expenses/{id}` | Edita/exclui despesa. | ✅ ADMIN |
| GET/POST | `/api/admin/finance/origins` | Lista e cria origens de venda/despesa. | ✅ ADMIN |
| PUT/DELETE | `/api/admin/finance/origins/{id}` | Edita/exclui origem sem uso. | ✅ ADMIN |
| GET/PUT | `/api/admin/finance/settings` | Lê/salva a margem do site (fração). | ✅ ADMIN |
| GET/POST | `/api/admin/finance/stock-items` | Lista e cria itens avulsos de estoque. | ✅ ADMIN |
| PUT/DELETE | `/api/admin/finance/stock-items/{id}` | Edita/exclui item avulso. | ✅ ADMIN |
| POST/GET | `/api/admin/finance/stock-items/{id}/movements` | Movimenta e lista histórico do item. | ✅ ADMIN |
| GET/POST | `/api/admin/finance/recipes` | Lista e cria fichas de precificação. | ✅ ADMIN |
| POST | `/api/admin/finance/recipes/simulate` | Simula preço sugerido sem gravar. | ✅ ADMIN |
| PUT/DELETE | `/api/admin/finance/recipes/{id}` | Edita/exclui ficha. | ✅ ADMIN |
| GET/POST | `/api/admin/finance/supplies` | Lista e cria insumos. | ✅ ADMIN |
| PUT/DELETE | `/api/admin/finance/supplies/{id}` | Edita/exclui insumo. | ✅ ADMIN |

### 📰 Blog (`/api/blog`)
| Método | Rota | Descrição | Auth |
|--------|------|-----------|------|
| GET | `/api/blog/categories` | Lista categorias. | ❌ |
| GET | `/api/blog/posts` | Lista posts. | ❌ |
| GET | `/api/blog/posts/{id}` | Busca post por ID. | ❌ |
| GET | `/api/blog/posts/slug/{slug}` | Busca post por slug. | ❌ |
| GET | `/api/blog/posts/{postId}/comments` | Lista comentários. | ❌ |
| POST | `/api/blog/posts/{postId}/comments` | Adiciona comentário. | ✅ |

### 💳 Assinaturas (`/api/subscriptions`)
| Método | Rota | Descrição | Auth |
|--------|------|-----------|------|
| GET | `/api/subscription-plans` | Lista planos. | ❌ |
| POST | `/api/subscription-plans` | Cria plano. | ✅ ADMIN |
| PUT | `/api/subscription-plans/{id}` | Atualiza plano. | ✅ ADMIN |
| DELETE | `/api/subscription-plans/{id}` | Remove plano. | ✅ ADMIN |
| GET | `/api/subscriptions/{id}/coupons` | Lista cupons. | ✅ |
| POST | `/api/subscriptions/{id}/coupons/validate` | Valida cupom. | ✅ |

### 🎯 Marketing (`/api/marketing`)
| Método | Rota | Descrição | Auth |
|--------|------|-----------|------|
| GET | `/api/marketing/coupons` | Lista cupons. | ✅ |
| POST | `/api/marketing/coupons` | Cria cupom. | ✅ ADMIN |
| PUT | `/api/marketing/coupons/{id}` | Atualiza cupom. | ✅ ADMIN |
| DELETE | `/api/marketing/coupons/{id}` | Remove cupom. | ✅ ADMIN |
| POST | `/api/marketing/abandoned-cart/recover` | Recupera carrinho. | ✅ |
| GET | `/api/marketing/favorites` | Lista favoritos. | ✅ |
| POST | `/api/marketing/favorites` | Adiciona favorito. | ✅ |
| DELETE | `/api/marketing/favorites/{id}` | Remove favorito. | ✅ |

### 👤 Admin (`/api/admin`)
| Método | Rota | Descrição | Auth |
|--------|------|-----------|------|
| GET | `/api/admin/users` | Lista usuários. | ✅ ADMIN |
| POST | `/api/admin/users` | Cria usuário. | ✅ ADMIN |
| PUT | `/api/admin/users/{id}` | Atualiza usuário. | ✅ ADMIN |
| DELETE | `/api/admin/users/{id}` | Remove usuário. | ✅ ADMIN |
| GET | `/api/admin/payments` | Lista pagamentos. | ✅ ADMIN |
| GET | `/api/admin/stock-alerts/config` | Configura alertas. | ✅ ADMIN |
| POST | `/api/admin/creators/{id}/approve` | Aprova criador. | ✅ ADMIN |

### 📑 Fiscal (`/api/fiscal`)
| Método | Rota | Descrição | Auth |
|--------|------|-----------|------|
| POST | `/api/fiscal/invoice` | Emite nota fiscal. | ✅ |
| GET | `/api/fiscal/invoice/{id}` | Consulta nota. | ✅ |
| POST | `/api/fiscal/invoice/{id}/cancel` | Cancela nota. | ✅ ADMIN |

### 📄 Documentos (`/api/documents`)
| Método | Rota | Descrição | Auth |
|--------|------|-----------|------|
| POST | `/api/documents/validate` | Valida documento (CPF/CNPJ). | ❌ |

### ⚙️ Configurações (`/api/configs`)
| Método | Rota | Descrição | Auth |
|--------|------|-----------|------|
| GET | `/api/configs/public` | Configurações públicas. | ❌ |
| GET | `/api/configs/ai` | Lista IAs. | ✅ ADMIN |
| POST | `/api/configs/ai` | Cria IA. | ✅ ADMIN |

### 📊 Dashboard (`/api/dashboard`)
| Método | Rota | Descrição | Auth |
|--------|------|-----------|------|
| GET | `/api/dashboard/metrics` | Métricas do dashboard. | ✅ ADMIN |
| GET | `/api/dashboard/products` | Gestão de produtos. | ✅ ADMIN |

### 📧 Contato/CRM (`/api/crm`)
| Método | Rota | Descrição | Auth |
|--------|------|-----------|------|
| POST | `/api/crm/contact` | Cria contato. | ❌ |
| POST | `/api/crm/message` | Envia mensagem. | ✅ |

### 🧑‍🎨 Criador (`/api/creator`)
| Método | Rota | Descrição | Auth |
|--------|------|-----------|------|
| POST | `/api/creator/apply` | Candidatura a criador. | ✅ |
| GET | `/api/creator/profile` | Perfil do criador. | ✅ |
| GET | `/api/creator/metrics` | Métricas. | ✅ |
| GET | `/api/creator/commissions` | Comissões. | ✅ |
| GET | `/api/creator/{code}/validate` | Valida código. | ❌ |

---

## 📡 9. Comunicação Assíncrona & Zero-Polling

O sistema de comunicação (e-mails) foi evoluído de um modelo de polling (consulta periódica) para um modelo **Totalmente Reativo (Push)**.

### 🧩 Mecanismos
1. **Push (Event-Driven)**: Novos e-mails disparam um `EmailCreatedEvent`. O `EmailEventListener` captura o evento e realiza o envio assíncrono imediato (`@Async`).
2. **Dynamic Retries**: Falhas de envio agendam re-tentativas pontuais via `TaskScheduler`, eliminando a necessidade de varredura constante no banco de dados.
3. **Startup Sweep**: O `EmailQueueJob` foi simplificado para rodar apenas uma vez na inicialização (`ApplicationReadyEvent`), recuperando e-mails que ficaram no limbo devido a paradas de servidor.

---

## 🧪 10. Como Usar a API

### 🔑 Autenticação

A API utiliza JWT (JSON Web Token) para autenticação. Para acessar endpoints protegidos:

1. **Faça login** para obter o token:
```bash
curl -X POST http://localhost:8000/api/auth/login \
  -H "Content-Type: application/json" \
  -H "X-App-ID: store" \
  -d '{
    "email": "admin@atelie.com",
    "password": "sua-senha"
  }'
```

Resposta:
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "user": {
    "id": "uuid",
    "email": "admin@atelie.com",
    "role": "ADMIN"
  }
}
```

2. **Use o token** nas requisições subsequentes:
```bash
curl -X GET http://localhost:8000/api/products \
  -H "Authorization: Bearer SEU_TOKEN_AQUI" \
  -H "Content-Type: application/json"
```

### 📦 Exemplos de Requisições

#### Listar produtos (público)
```bash
curl -X GET "http://localhost:8000/api/products?active=true&page=0&size=10&categoryId=uuid"
```

#### Criar produto (ADMIN/EMPLOYEE)
```bash
curl -X POST http://localhost:8000/api/products \
  -H "Authorization: Bearer SEU_TOKEN_AQUI" \
  -H "Content-Type: multipart/form-data" \
  -F "product={\"name\":\"Produto Exemplo\",\"price\":99.90,\"categoryId\":\"uuid\",\"active\":true}" \
  -F "images=@/caminho/para/imagem.jpg"
```

#### Atualizar produto (ADMIN/EMPLOYEE)
```bash
curl -X PUT "http://localhost:8000/api/products/{id}" \
  -H "Authorization: Bearer SEU_TOKEN_AQUI" \
  -H "Content-Type: multipart/form-data" \
  -F "product={\"name\":\"Produto Atualizado\",\"price\":149.90}" \
  -F "images=@/caminho/para/nova-imagem.jpg"
```

#### Atualização parcial (PATCH)
```bash
curl -X PATCH "http://localhost:8000/api/products/{id}" \
  -H "Authorization: Bearer SEU_TOKEN_AQUI" \
  -H "Content-Type: application/json" \
  -d '{
    "active": false,
    "price": 79.90
  }'
```

#### Criar pedido (Checkout)
```bash
curl -X POST http://localhost:8000/api/checkout \
  -H "Authorization: Bearer SEU_TOKEN_AQUI" \
  -H "Content-Type: application/json" \
  -d '{
    "customerName": "João Silva",
    "customerEmail": "joao@email.com",
    "paymentMethod": "credit_card",
    "items": [
      {
        "productId": "uuid-produto",
        "variantId": "uuid-variante",
        "quantity": 2
      }
    ],
    "shipping": {
      "street": "Rua Exemplo",
      "number": "123",
      "complement": "Apto 1",
      "neighborhood": "Centro",
      "city": "São Paulo",
      "state": "SP",
      "zipCode": "01000-000",
      "price": 15.90,
      "serviceId": 1
    },
    "couponCode": "DESCONTO10"
  }'
```

#### Calcular frete
```bash
curl -X POST http://localhost:8000/api/shipping/quotes \
  -H "Content-Type: application/json" \
  -d '{
    "cep": "01000-000",
    "subtotal": 199.90,
    "items": [
      {
        "variantId": "uuid-variante",
        "quantity": 2
      }
    ]
  }'
```

#### Sincronizar carrinho
```bash
curl -X PUT http://localhost:8000/api/cart \
  -H "Authorization: Bearer SEU_TOKEN_AQUI" \
  -H "Content-Type: application/json" \
  -d '{
    "items": [
      {
        "id": "uuid-item",
        "variantId": "uuid-variante",
        "quantity": 3
      }
    ]
  }'
```

#### Ajustar estoque (ADMIN)
```bash
curl -X POST "http://localhost:8000/api/inventory/{variantId}" \
  -H "Authorization: Bearer SEU_TOKEN_AQUI" \
  -H "Content-Type: application/json" \
  -d '{
    "type": "ADJUSTMENT",
    "quantity": 10,
    "reason": "Ajuste de inventário",
    "referenceId": "REF-001"
  }'
```

### 🔍 Filtros e Paginação

A API suporta paginação e filtros via query params:

```bash
# Listar produtos com filtros
curl -X GET "http://localhost:8000/api/products?q=camiseta&categoryId=uuid&page=0&size=20&sort=name,asc"

# Listar pedidos do usuário
curl -X GET "http://localhost:8000/api/orders/me?page=0&size=10&sort=createdAt,desc"

# Listar categorias
curl -X GET "http://localhost:8000/api/categories?page=0&size=20"
```

Parâmetros comuns:
- `page`: número da página (0-based)
- `size`: tamanho da página (padrão: 20)
- `sort`: ordenação (ex: `name,asc` ou `createdAt,desc`)
- `q`: busca textual
- `categoryId`: filtro por categoria
- `active`: filtro por status ativo

### 🌐 Swagger/OpenAPI

Com o perfil `dev` ativo e `SPRING_DOC_ENABLED=true`, acesse:
- **Swagger UI**: `http://localhost:8000/swagger-ui.html`
- **OpenAPI JSON**: `http://localhost:8000/v3/api-docs`

> [!NOTE]
> Swagger está desabilitado em ambiente de produção (`prod`).

---

## 🛡️ 6. Segurança & Integrações

### 🔐 Autenticação JWT
- **Login**: Gera um token assinado (HS256) válido por 24h.
- **Autorização**: Roles `ADMIN`, `EMPLOYEE`, `CUSTOMER`.
- **Injeção**: `@PreAuthorize("hasRole('ADMIN')")` em nível de método.

### 🔗 Integrações (Gateways)
O backend atua como um hub para serviços externos, encapsulados na camada `infrastructure`:
- **Mercado Pago**: Processamento de pagamentos e estornos.
- **Melhor Envio / J3Flex**: Cálculo de frete e geração de etiquetas.
- **Google Gemini**: Geração de descrições e SEO via IA.

---

## ⚙️ 7. Gestão de Configurações e Ambiente

O projeto utiliza o sistema de **Spring Profiles** multi-arquivo para garantir a separação total entre ambientes e a proteção de dados sensíveis.

#### 📁 Estrutura de Arquivos

1. **[`application.yml`](file:///home/imdias/workspace/AtelieFilhosDeAruanda-/backend/src/main/resources/application.yml)**:
- **Base Comum**: Contém configurações que não variam (ex: Jackson, Mail Host, Cloudinary URL mapping).
- **Mapeador de Segredos**: Faz a ponte entre as variáveis do `${.env}` e as propriedades do Spring.
- **Default**: Assume o perfil `dev` se nenhum outro for especificado.
- **Google Shopping Feed**: `app.google-shopping.feed` com baseUrl, brand, storeName, storeDescription, defaultCategoryId (5144 = Vestuário).

2. **[`application-dev.yml`](file:///home/imdias/workspace/AtelieFilhosDeAruanda-/backend/src/main/resources/application-dev.yml)**:
   - Focado em produtividade local.
   - Banco: `localhost`.
   - APIs: Modo `sandbox`.

3. **[`application-test.yml`](file:///home/imdias/workspace/AtelieFilhosDeAruanda-/backend/src/main/resources/application-test.yml)**:
   - Usado exclusivamente para a suíte de testes (DDT).
   - Banco: Base de dados separada ou em memória (dependendo da spec).
   - Hibernate: `ddl-auto: create-drop`.

4. **[`application-prod.yml`](file:///home/imdias/workspace/AtelieFilhosDeAruanda-/backend/src/main/resources/application-prod.yml)**:
   - Focado em segurança e performance.
   - Banco: Placeholder para JDBC de produção.
   - APIs: Modo `production`.
   - Segurança: Swagger desabilitado e validação estrita de schema.

---

### A "Regra de Ouro" das Configurações

1. **Credenciais no `.env`**: Usuários, Senhas, Tokens e Segredos.
2. **Configurações nos `.yml`**: Hosts, Portas, Timeouts, Modos (Sandbox/Prod).

#### 🔄 Troca de Perfil na Prática
- **Terminal (Variável de Ambiente)**: `export SPRING_PROFILES_ACTIVE=prod`
- **Comando Java CLI**: `java -jar app.jar --spring.profiles.active=prod`
- **IDE (VM Options)**: `-Dspring.profiles.active=dev`

---

## 🚀 8. Guia do Desenvolvedor

### Adicionando uma Nova Funcionalidade
1. **Domain**: Crie o modelo e a porta (interface) se houver integração externa.
2. **Infrastructure**: Implemente a persistência ou o gateway externo.
3. **Application**: Crie o Service e a lógica do caso de uso.
4. **API**: Crie o Controller e os DTOs (Records).
5. **Teste**: Implemente testes DDT em `src/test` seguindo o [MAP_SPEC.md](file:///home/imdias/workspace/AtelieFilhosDeAruanda-/docs-ai/MAP_SPEC.md).

---

### Outdoor da loja (V14)
- Domínio em `domain/outdoor`, serviço em `application/service/outdoor`, DTOs em `application/dto/outdoor`.
- APIs: `GET /api/home/outdoor` (público) e CRUD em `/api/admin/outdoor/banners` (admin).
- Detalhes em `docs/spec/outdoor.md` e `backend/docs/outdoor.md`.

---

*Este documento será atualizado conforme a evolução do faturamento e integrações. Última atualização: 2026-11-18 (Outdoor da loja).*

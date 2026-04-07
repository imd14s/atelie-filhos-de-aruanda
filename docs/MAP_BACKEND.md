# ⚙️ MAPA DE CONTEXTO: Backend (Java / Spring Boot)

## 📖 1. Visão Geral
O **Backend** do Ateliê Filhos de Aruanda é o motor de processamento e o garantidor da integridade de dados do ecossistema. Desenvolvido em Java com Spring Boot, ele segue rigorosamente os princípios da **Clean Architecture**.

### 🛠️ Tech Stack
- **Linguagem**: Java 17+ (uso intensivo de Records para DTOs).
- **Framework**: Spring Boot 3.x (Web, Security, Data JPA).
- **Persistência**: PostgreSQL / MySQL (Hibernate/JPA).
- **Mapeamento**: MapStruct (conversão entre Domain e DTO/Entity).
- **Segurança**: Spring Security + JWT + BCrypt.
- **Validação**: ArchUnit (Integridade da Arquitetura).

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
| **User** | Autenticação e RBAC. | `id`, `email`, `password`, `role`. |
| **Product** | Catálogo de itens vendáveis. | `id`, `name`, `price`, `categoryId`, `active`. |
| **Order** | Registro de transação comercial. | `id`, `status`, `totalAmount`, `paymentIdExternal`. |
| **Payment** | Integração com gateway financeiro. | `id`, `method`, `status`, `orderId`. |

---

## 🔌 4. Catálogo de APIs (RESTful)

O backend expõe endpoints agrupados por domínios de negócio.

### 🛍️ Domínio de Vendas (Checkout & Pedidos)
| Método | Rota | Descrição |
|--------|------|-----------|
| POST | `/api/checkout` | Cria um novo pedido e inicia pagamento. |
| GET | `/api/orders/{id}` | Recupera detalhes de um pedido específico. |
| POST | `/api/orders/webhook/mercadopago` | Recebe atualização de status de pagamento (HMAC). |

### 🎨 Domínio de Catálogo
| Método | Rota | Descrição |
|--------|------|-----------|
| GET | `/api/products` | Listagem pública de produtos ativos. |
| POST | `/api/admin/products` | Criação de produto (Proteção: ADMIN). |
| PUT | `/api/admin/products/{id}` | Atualização completa de produto. |

---

## 🛡️ 5. Segurança & Integrações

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

## ⚙️ 6. Gestão de Configurações e Ambiente

O projeto utiliza o sistema de **Spring Profiles** multi-arquivo para garantir a separação total entre ambientes e a proteção de dados sensíveis.

#### 📁 Estrutura de Arquivos

1. **[`application.yml`](file:///home/imdias/workspace/AtelieFilhosDeAruanda-/backend/src/main/resources/application.yml)**:
   - **Base Comum**: Contém configurações que não variam (ex: Jackson, Mail Host, Cloudinary URL mapping).
   - **Mapeador de Segredos**: Faz a ponte entre as variáveis do `${.env}` e as propriedades do Spring.
   - **Default**: Assume o perfil `dev` se nenhum outro for especificado.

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

## 🚀 7. Guia do Desenvolvedor

### Adicionando uma Nova Funcionalidade
1. **Domain**: Crie o modelo e a porta (interface) se houver integração externa.
2. **Infrastructure**: Implemente a persistência ou o gateway externo.
3. **Application**: Crie o Service e a lógica do caso de uso.
4. **API**: Crie o Controller e os DTOs (Records).
5. **Teste**: Implemente testes DDT em `src/test` seguindo o [MAP_SPEC.md](file:///home/imdias/workspace/AtelieFilhosDeAruanda-/docs-ai/MAP_SPEC.md).

---

*Este documento será atualizado conforme a evolução do faturamento e integrações. Última atualização: 2026-04-05 (Sprint 13).*
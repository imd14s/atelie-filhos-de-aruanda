# ⚙️ MAPA DE CONTEXTO: BACKEND

## 📌 Stack Tecnológica
- Java 17
- Spring Boot 3
- Maven
- Arquitetura: Clean Architecture / Hexagonal (Estrita)

## 🏗️ Estrutura de Camadas (Regras de Isolamento)
O backend está no pacote `com.atelie.ecommerce`. A violação destas regras causará falha na revisão.

### 1. `api/` (Interface Adapters / Controllers)
- **O que faz:** Recebe requisições HTTP seguindo as normas RESTFULL e retorna respostas (DTOs).
- **Regras:** 
  - SÓ pode injetar classes de `application/service/`.
  - NUNCA injetar Repositories ou acessar `infrastructure/` diretamente.
  - **DTOs Específicos:** Usar sempre DTOs distintos para criação (`*CreateRequest`) e atualização (`*UpdateRequest`).
  - **RESTful Strict:** `POST` para criação (ID gerado pelo servidor), `PUT` para atualização total (ID obrigatório no Path e preservado), `PATCH` para atualizações parciais.
  - Usar sempre os DTOs de `api/[dominio]/dto/`.
  - Tratamento de erro padronizado via `api/common/exception/GlobalExceptionHandler.java`.

### 2. `application/` (Use Cases / Services)
- **O que faz:** Orquestração da lógica de negócio.
- **Regras:**
  - Contém serviços e listeners (`application/service/`, `application/listener/`).
  - Interage com interfaces do `domain/` (Ports) para buscar dados.
  - Não deve conter anotações de infraestrutura pesada (como `@Entity` ou integrações web específicas).

### 3. `domain/` (Core / Entities / Ports)
- **O que faz:** O coração do sistema.
- **Build Guard:** Respeite rigorosamente o script `pre-push.sh` e as validações de arquitetura.
- **Padrão RESTful:** Toda API deve seguir as normas RESTful (POST para criação, PUT para atualização total, PATCH para parcial).
- **DTOs Obrigatórios:** Toda entrada e saída da camada `api` deve usar DTOs específicos. Proibido retornar entidades JPA diretamente.
- **Regras:**
  - PROIBIDO dependências do Spring Data (ex: `@Entity`, `@Table`, `@Column`). Aqui são apenas POJOs puros (Records ou Classes).
  - Interfaces de repositórios (ex: `InventoryRepository.java`) ficam aqui, mas a implementação fica na `infrastructure/`.
  - Contém eventos de domínio (`domain/[dominio]/event/`).

### 4. `infrastructure/` (Frameworks / DB / External Services)
- **O que faz:** Implementação técnica. Banco de dados, segurança, clientes externos.
- **Regras:**
  - `infrastructure/persistence/`: Aqui ficam as entidades JPA (`*Entity.java`) e as interfaces do Spring Data JPA.
  - `infrastructure/security/`: Filtros JWT, configurações de WebSecurity.
  - `infrastructure/service/`: Implementação de gateways, clientes externos (MelhorEnvio, MercadoPago, etc).

## 📐 Padrões do Projeto (Definitivos)

### 1. Nomenclatura de Ambientes
- **Padrão:** Sempre em **CAIXA ALTA** (`PRODUCTION`, `STAGING`, `DEVELOPMENT`).
- **Motivo:** O backend Java utiliza literais em maiúsculas (`"PRODUCTION"`) para buscar configurações no orchestrator.
- **Impacto:** Seeds e migrações SQL devem inserir chaves de ambiente exatamente como o código as solicita (Case Sensitive no DB).

### 2. Normalização de CEP
- **Regra:** Todo CEP deve ser normalizado para conter apenas números antes de qualquer processamento lógico ou busca em banco/conjuntos.
- **Método:** `cep.replaceAll("\\D+", "")`.

### 3. Testes Orientados a Dados (DDT)
- **Padrão:** Seguir a Skill `data-driven-testing`.
- **Implementação:** Usar `Record` do Java 21 como envelope de dados em `@ParameterizedTest` com `@MethodSource`.

### 4. Padrões de Pagamento (Mercado Pago)
- **Dinamismo:** Valores de parcelamento e descontos NUNCA devem ser fixos no frontend. Devem ser consultados via `PublicConfigController`.
- **Drivers:** Integrações com gateways externos devem seguir o padrão `PaymentDriver`, isolando a lógica de SDKs de terceiros na camada de `infrastructure`.
- **Descontos:** O desconto de PIX é configurado no admin e propagado como `pixDiscountPercent`.

### 5. Service Engine e Actions
- **Extensibilidade:** Novos fluxos de integração (como busca de parcelas) devem ser registrados como novas `actions` nos drivers existentes (ex: `GET_INSTALLMENTS`).

### 6. Zero Trust & Integridade Financeira (CRÍTICO)
- **Autoridade Única:** O Backend é a única fonte da verdade para Preços, Fretes e Descontos.
- **Validação de Entrada:** NUNCA confie em valores monetários (`amount`, `shippingCost`, `discount`) vindos do frontend em requisições de criação de Pedido ou Pagamento.
- **Recálculo Obrigatório:** Todo pedido deve ter seu total, fretes e cupons recalculados no backend consultando o Banco de Dados e serviços de cotação internos antes da persistência.
- **Discrepâncias:** Qualquer divergência entre o valor enviado pelo frontend e o calculado pelo backend deve disparar um log de aviso (`WARN`) de segurança e o valor do backend deve prevalecer.

## 🧪 Estrutura de Testes (src/test/java)
- **Testes Unitários:** Devem espelhar a estrutura de pacotes principal. A camada `domain/` e `application/` devem ser testadas exclusivamente com JUnit 5 + Mockito, sem contexto Spring.
- **Testes de Integração:** Destinados à `infrastructure/` (repositórios JPA), utilizando Testcontainers para levantar bancos de dados isolados.
- **Testes E2E:** Destinados à `api/`, utilizando REST Assured para simular chamadas HTTP completas aos Controllers.

## 🧩 Domínios Principais Existentes (Silos)
Quando criar features, siga o isolamento dos diretórios abaixo. Não misture contextos.
- `admin` (Gestão e regras de tenant)
- `auth` (Autenticação, JWT)
- `blog` (Artigos, Categorias, Comentários e Respostas)
- `catalog` (Produtos, Categorias, Variantes)
- `checkout` & `cart` (Carrinho e finalização)
- `fiscal` (Integração de Notas Fiscais, Bling, Tiny)
- `marketing` (Cupons, Campanhas, Carrinho Abandonado)
- `notification` (Notificações de Staff e Alertas internos)
- `order` (Pedidos)
- `payment` (Mercado Pago, Cartões, Pix)
- `serviceengine` (Motor de regras dinâmicas e roteamento de serviços)
- `shipping` (Frete, MelhorEnvio)
- `subscription` (Assinaturas e recorrência)

## 🧠 Regras de Negócio do Backend

### 1. Integridade de Catálogo (Produtos e Variantes)
- **Variante Pai (Main):** Todo produto deve possuir exatamente uma variante marcada como principal (`isMain`). Se nenhuma for definida, o sistema elegerá a primeira ativa.
- **Sucessão Automática:** Se a variante pai for removida, a próxima variante ativa assume automaticamente os dados base (preço, imagem, etc).
- **Campos Obrigatórios:** 
  - Produto: Categoria (`category_id`).
  - Variante: Nome (`name`) e Preço (`price`).
  - Variante Principal: Peso e Dimensões (para cálculo de frete).
- **Geração Automática:** 
  - **IDs (UUIDs):** Geração exclusiva no Backend para garantir integridade JPA.
  - **SKU:** Gerado a partir do nome + timestamp se enviado vazio.
  - **GTIN/EAN:** Gerado EAN interno se enviado vazio.
- **Integridade de Mídia e Capas (CRÍTICO):**
  - **Capa Única:** Cada variante deve ter no máximo UMA imagem marcada como capa (`isCover = true`).
  - **Fluxo Atômico:** O `ProductService.syncMedia` realiza um `flush()` manual no `EntityManager` após limpar capas antigas e antes de definir a nova, prevenindo conflitos de unicidade (`idx_product_media_cover`) no Hibernate.
  - **Fallback de Capa:** Se nenhuma capa for definida, a primeira IMAGEM da lista é eleita automaticamente como capa. Vídeos nunca são eleitos como capa.
  - **Setters Proxy:** `ProductEntity` possui getters proxy para campos de preço/nome/dimensões delegando para a variante principal, mas os setters são silenciados. Alterações de estado devem ser feitas via `ProductService` ou manipulando as variantes diretamente.

### 2. Marketing e Descontos (Cupons)
- **Teto de Desconto (50%):** Sob nenhuma hipótese o sistema permite descontos superiores a 50% do valor total. Cupons percentuais são limitados a `50.00`. Para cupons fixos, o desconto não pode reduzir o carrinho em mais de 50%.

### 3. Segurança e Integridade Financeira (CRÍTICO)
- **Autoridade Única:** O Backend é a única fonte da verdade para Preços, Fretes e Descontos.
- **Recálculo Obrigatório:** Todo pedido tem totais e fretes recalculados no backend antes da persistência, ignorando valores monetários enviados pelo frontend.

### 4. Ambientes e Credenciais
- **Ambientes:** Apenas `Test` e `Prod`.
- **Credenciais Dinâmicas:** Armazenadas de forma segura no Banco de Dados (Pagamento, Envio, E-mail, Analytics). O `.env` contém apenas variáveis de infraestrutura estática.

### 5. Resiliência do Histórico de Pedidos (Auto-suficiência)
- **Exclusão de Produtos:** O sistema permite a exclusão física ("Hard Delete") de produtos via Dashboard Admin.
- **Integridade de Pedidos:** Para que o histórico financeiro não seja quebrado, a tabela `order_items` armazena de forma redundante: `product_name`, `product_sku` e `product_image_url` no momento da criação do pedido.
- **Constraints:** As chaves estrangeiras `product_id` e `variant_id` em `order_items` são configuradas como `ON DELETE SET NULL`. Isso garante que o pedido sobreviva à exclusão do produto original, mantendo a legibilidade visual e financeira.
- **Cascades Secundários:** Dependências efêmeras (Avaliações, Favoritos, Perguntas, Histórico de Visualização) são deletadas em cascata (`ON DELETE CASCADE`) junto com o produto.

### 6. Imutabilidade e Identidade
- **UUID Imutável:** Uma vez criado, o ID (`UUID`) de uma entidade (Produto, Variante, Categoria) NUNCA deve ser alterado.
- **Ações Internas:** Devem sempre referenciar o recurso pelo ID.
- **Ações Externas (SEO/Busca):** Devem utilizar o `slug` ou `title` para identificação amigável.
- **Preservação em Update:** Em operações de `PUT`, o Service é obrigado a garantir que os IDs das sub-entidades (como Variantes) sejam preservados se os registros correspondentes já existirem no banco.

## 🔄 Fluxo Obrigatório para Nova Feature (Exemplo: "Banner")
1. Crie a interface de persistência pura em `domain/banner/BannerRepository.java`.
2. Escreva testes isolados e falhos em `src/test/java/.../domain/banner/`.
3. Crie a Entidade JPA em `infrastructure/persistence/banner/BannerEntity.java`.
4. Crie o Repositório JPA em `infrastructure/persistence/banner/JpaBannerRepository.java` (implementando `BannerRepository`).
5. Crie a lógica em `application/service/banner/BannerService.java` iterando até os testes unitários passarem.
6. Crie DTOs em `api/banner/dto/`.
7. Crie o EndPoint em `api/banner/BannerController.java` e valide com testes REST Assured.
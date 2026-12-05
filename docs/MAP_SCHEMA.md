# 🗄️ DATABASE SCHEMA - ATELIÊ FILHOS DE ARUANDA

Este documento é o dicionário de dados oficial e exaustivo do banco de dados. Cada tabela é detalhada com foco em tipos, constraints e finalidade.

---

## 👥 1. NÚCLEO DE USUÁRIOS E SEGURANÇA

### Tabela: `users`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK**, `DEFAULT gen_random_uuid()` | ID Único. |
| `name` | `VARCHAR(255)` | **NOT NULL** | Nome completo. |
| `email` | `VARCHAR(255)` | **NOT NULL**, **UNIQUE** | E-mail de login. |
| `password` | `VARCHAR(255)` | | Hash da senha. |
| `role` | `VARCHAR(20)` | **DEFAULT 'CUSTOMER'** | Roles: `CUSTOMER`, `ADMIN`. |
| `active` | `BOOLEAN` | **DEFAULT TRUE** | Conta ativa/inativa. |
| `email_verified` | `BOOLEAN` | **DEFAULT FALSE** | E-mail confirmado. |
| `verification_token` | `VARCHAR(255)` | | Token para confirmação. |
| `reset_password_token` | `VARCHAR(255)` | | Token de recuperação. |
| `photo_url` | `VARCHAR(512)` | | URL da imagem de perfil. |
| `google_id` | `VARCHAR(255)` | | ID do Google (OAuth). |
| `mp_customer_id` | `VARCHAR(100)` | | ID cliente no Mercado Pago. |
| `cellphone` | `VARCHAR(20)` | | Número de celular do usuário. |
| `document` | `VARCHAR(20)` | | CPF ou CNPJ do usuário. |
| `document_type` | `VARCHAR(20)` | | Tipo do documento (CPF/CNPJ). |
| `subscribed_newsletter`| `BOOLEAN` | **DEFAULT FALSE** | Consentimento de marketing. |
| `created_at` | `TIMESTAMP` | **DEFAULT NOW()** | Data criação. |
| `updated_at` | `TIMESTAMP` | **DEFAULT NOW()** | Data atualização. |

### Tabela: `user_addresses`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | ID do endereço. |
| `user_id` | `UUID` | **FK** (`users.id`) **CASCADE** | Dono do endereço. |
| `label` | `VARCHAR(50)` | **DEFAULT 'Principal'** | Ex: Casa, Trabalho. |
| `street` | `VARCHAR(255)` | **NOT NULL** | Logradouro. |
| `number` | `VARCHAR(20)` | **NOT NULL** | Número. |
| `complement` | `VARCHAR(100)` | | Apto, porta, etc. |
| `neighborhood` | `VARCHAR(100)` | **NOT NULL** | Bairro. |
| `city` | `VARCHAR(100)` | **NOT NULL** | Município. |
| `state` | `VARCHAR(2)` | **NOT NULL** | UF. |
| `zip_code` | `VARCHAR(10)` | **NOT NULL** | CEP. |
| `is_default` | `BOOLEAN` | **DEFAULT FALSE** | Endereço padrão entrega. |

---

## 📦 2. CATÁLOGO E PRODUTOS (V26)

### Tabela: `categories`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `name` | `VARCHAR(255)` | **UNIQUE**, **NOT NULL** | Nome da categoria. |
| `slug` | `VARCHAR(255)` | **UNIQUE**, **NOT NULL** | URL Amigável. |
| `description` | `TEXT` | | Descrição SEO. |
| `active` | `BOOLEAN` | **DEFAULT TRUE** | Visibilidade na loja. |

### Tabela: `products`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | Agrupador pai. |
| `category_id` | `UUID` | **FK** (`categories.id`) | Vínculo hierárquico. |
| `slug` | `VARCHAR(255)` | **UNIQUE**, **NOT NULL** | URL Amigável. |
| `active` | `BOOLEAN` | **DEFAULT TRUE** | Ativo/Inativo global. |
| `alert_enabled` | `BOOLEAN` | **DEFAULT FALSE** | Notificações de preço. |
| `last_notified_price` | `DECIMAL(19,2)` | | Histórico p/ alertas. |
| `parent_variant_id` | `UUID` | | **Campo legado**: Referência interna. |

### Tabela: `product_variants`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | SKU ID. |
| `product_id` | `UUID` | **FK** (`products.id`) | Produto pai. |
| `sku` | `VARCHAR(100)` | **UNIQUE** | Código estoque. |
| `is_main` | `BOOLEAN` | **DEFAULT FALSE** | Exibição padrão no card. |
| `name` | `VARCHAR(255)` | **NOT NULL** | Nome da variante (V26). |
| `description` | `TEXT` | | Descritivo da variante (V26). |
| `price` | `DECIMAL(19,2)` | **NOT NULL** | Valor de venda. |
| `original_price` | `DECIMAL(19,2)` | | Preço riscado (V26). |
| `stock_quantity` | `INTEGER` | **DEFAULT 0** | Saldo estoque. |
| `weight` | `DECIMAL(10,3)` | | Peso p/ frete (KG, V26). |
| `height` | `DECIMAL(10,2)` | | Altura (CM, V26). |
| `width` | `DECIMAL(10,2)` | | Largura (CM, V26). |
| `length` | `DECIMAL(10,2)` | | Comprimento (CM, V26). |
| `color` | `VARCHAR(50)` | | Cor da variante (V27). |
| `size` | `VARCHAR(50)` | | Tamanho da variante (V27). |
| `active` | `BOOLEAN` | **DEFAULT TRUE** | Status do SKU. |

### Tabela: `product_media` (Novo V26)
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `product_id` | `UUID` | **FK** (`products.id`) | |
| `variant_id` | `UUID` | **FK** (`product_variants.id`) | |
| `url` | `VARCHAR(512)` | **NOT NULL** | Link da mídia. |
| `type` | `VARCHAR(100)` | **DEFAULT 'IMAGE'** | `IMAGE` ou `VIDEO` (V2). |
| `is_cover` | `BOOLEAN` | **DEFAULT FALSE** | Capa principal. |
| `sort_order` | `INTEGER` | **DEFAULT 0** | Ordem na galeria. |

### Tabela: `home_highlights` (Novo V11)
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK**, default `gen_random_uuid()` | Identificador do destaque. |
| `variant_id` | `UUID` | **NOT NULL**, **UNIQUE**, **FK** (`product_variants.id`) **ON DELETE CASCADE** | Variante marcada como destaque da Home. |
| `position` | `INTEGER` | **NOT NULL** | Posição na ordem de exibição do carrossel (0 = primeiro). |
| `created_at` | `TIMESTAMPTZ` | **NOT NULL**, default `now()` | Data de criação do destaque. |

**Uso:** curadoria do carrossel "Destaques do Ateliê" da vitrine. A ordem do carrossel é a ordem
crescente de `position`. Sem limite de quantidade. Ver `docs/spec/home-highlights.md`.

### Tabela: `outdoor_banners` (Novo V14)
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK**, default `gen_random_uuid()` | Identificador do banner. |
| `title` | `VARCHAR(255)` | **NOT NULL** | Nome interno do banner. |
| `alt_text` | `VARCHAR(255)` | opcional | Texto alternativo da arte. |
| `image_desktop_url` | `VARCHAR(512)` | **NOT NULL** | Arte 1920x600 salva sem logo. |
| `image_mobile_url` | `VARCHAR(512)` | **NOT NULL** | Arte 800x600 salva sem logo. |
| `link_type` | `VARCHAR(20)` | **NOT NULL** | `VARIANT` ou `CUSTOM_URL`. |
| `variant_id` | `UUID` | **FK** (`product_variants.id`) **ON DELETE SET NULL** | Variante de destino; banner inválido continua editável no painel. |
| `custom_url` | `VARCHAR(2048)` | opcional | URL interna (`/`) ou externa (`http(s)://`). |
| `position` | `INTEGER` | **NOT NULL** | Ordem de exibição (0 = primeiro). |
| `created_at` / `updated_at` | `TIMESTAMPTZ` | **NOT NULL**, default `now()` | Auditoria. |

**Uso:** outdoor exibido antes do Hero na Home. Sem limite de banners; sem flag ativa. Ver `docs/spec/outdoor.md`.

---

## 🛒 3. VENDAS E CARRINHO

### Tabela: `orders`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `user_id` | `UUID` | **FK** (`users.id`) | **Nulo em pedidos guest** (V13): sem conta, a identidade é o `customer_email`. |
| `status` | `VARCHAR(100)` | **NOT NULL** | Status pedido (V2). |
| `total_amount` | `DECIMAL(19,2)` | **NOT NULL** | Valor final. |
| `shipping_cost` | `DECIMAL(19,2)` | | Frete calculado. |
| `tracking_code` | `VARCHAR(100)` | | Rastreio. |
| `customer_name` | `VARCHAR(255)` | | Nome no ato da compra. |
| `customer_email` | `VARCHAR(255)` | Index parcial `idx_orders_guest_email` (V13) | E-mail no ato da compra. Identidade do pedido guest. |
| `customer_phone` | `VARCHAR(50)` | | Telefone no ato da compra (V2). |
| `customer_document` | `VARCHAR(255)` | | Documento no ato da compra. |
| `payment_id` | `VARCHAR(255)` | | Ref. Mercado Pago. |

### Tabela: `order_items`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `order_id` | `UUID` | **FK** (`orders.id`) **CASCADE** | |
| `product_id` | `UUID` | **FK** (`products.id`) **SET NULL** | Link original (manual). |
| `variant_id` | `UUID` | **FK** (`product_variants.id`) **SET NULL**| Variante vendida. |
| `product_name` | `VARCHAR(255)` | **NOT NULL** | Nome gravado no ato da compra. |
| `product_sku` | `VARCHAR(255)` | | SKU gravado no ato da compra. |
| `product_image_url`| `VARCHAR(512)` | | Foto gravada no ato da compra. |
| `quantity` | `INTEGER` | **NOT NULL** | |
| `unit_price` | `DECIMAL(19,2)` | **NOT NULL** | Preço fixado. |
| `total_price` | `DECIMAL(19,2)` | **NOT NULL** | `unit_price * quantity`. |
| `discount` | `DECIMAL(19,2)` | | Descontos aplicados. |

### Tabela: `carts`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `user_id` | `UUID` | **UNIQUE**, **FK** (`users.id`) | Carrinho fixo por usuário. |

### Tabela: `cart_items`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `cart_id` | `UUID` | **FK** (`carts.id`) | |
| `variant_id` | `UUID` | **FK** (`product_variants.id`)| |
| `quantity` | `INTEGER` | **NOT NULL** | |

---

## 📢 4. MARKETING E FIDELIZAÇÃO

### Tabela: `coupons`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `code` | `VARCHAR(50)` | **UNIQUE**, **NOT NULL** | Código do cupom. |
| `type` | `VARCHAR(20)` | **NOT NULL** | `PERCENTAGE`/`FIXED`. |
| `value` | `NUMERIC(19,2)` | **NOT NULL** | Desconto máx: 50%. |
| `usage_limit` | `INTEGER` | | Limite total de usos. **Nulo = ilimitado** (V12). |
| `active` | `BOOLEAN` | **DEFAULT TRUE** | |

### Tabela: `coupon_usages`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `coupon_id` | `UUID` | **FK** (`coupons.id`) | |
| `user_id` | `UUID` | | Quem usou. **Nulo em uso guest** (V13). |
| `customer_email` | `VARCHAR(255)` | Index `idx_coupon_usages_coupon_email` (V13) | Identidade do uso guest — aplica o limite "1x por e-mail". |
| `order_id` | `UUID` | | Em qual pedido. |

### Tabela: `coupon_strip` (Novo V12)
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK**, default `gen_random_uuid()` | Configuração única da faixa. |
| `enabled` | `BOOLEAN` | **NOT NULL**, default `false` | Faixa exibida na loja? |
| `coupon_id` | `UUID` | **FK** (`coupons.id`) **ON DELETE SET NULL** | Cupom exibido na faixa (no máximo 1). |
| `created_at` | `TIMESTAMPTZ` | **NOT NULL**, default `now()` | Data de criação. |
| `updated_at` | `TIMESTAMPTZ` | **NOT NULL**, default `now()` | Data da última alteração. |

**Uso:** curadoria da faixa de cupom do topo da vitrine. Tabela **singleton** (uma única linha):
`enabled` liga/desliga a faixa e `coupon_id` guarda o cupom escolhido pelo admin. Desligar a faixa
**limpa** a seleção; excluir o cupom deixa a faixa sem cupom (`SET NULL`). Ver
`docs/spec/coupon-strip.md`.

---

## 🏠 5. INFRAESTRUTURA E CONFIGURAÇÕES

### Tabela: `system_config`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `config_key` | `VARCHAR(255)` | **PK** | Chave da config. |
| `config_value`| `TEXT` | | Valor simples. |
| `config_json` | `TEXT` | | Config complexa. |
| `version` | `INTEGER` | **DEFAULT 1** | Controle de versão. |

### Tabela: `email_queue`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `recipient` | `VARCHAR(255)` | **NOT NULL** | Destinatário. |
| `status` | `VARCHAR(20)` | **NOT NULL** | `PENDING`, `SENT`, `FAILED`. |
| `retry_count` | `INTEGER` | **DEFAULT 0** | Tentativas. |
| `last_attempt_at`| `TIMESTAMP` | | Última tentativa (V9). |

### Tabela: `configuracoes_ia`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `nome_ia` | `VARCHAR(255)` | **NOT NULL** | Ex: Gemini. |
| `api_key` | `VARCHAR(255)` | | Chave de API. |
| `pre_prompt` | `TEXT` | | Comportamento IA. |

### Tabela: `payment_providers`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `name` | `VARCHAR(255)` | | Nome do provedor. |
| `enabled` | `BOOLEAN` | **DEFAULT FALSE** | Status global. |
| `config` | `JSONB` | | Configurações gerais. |
| `created_at` | `TIMESTAMP` | **DEFAULT NOW()** | |
| `updated_at` | `TIMESTAMP` | **DEFAULT NOW()** | |

### Tabela: `service_provider_configs`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `provider_id` | `UUID` | **FK** | Referência ao provedor. |
| `environment` | `VARCHAR(20)`| **NOT NULL** | `TEST` ou `PROD`. |
| `config_json` | `JSON` | **NOT NULL** | Parâmetros dinâmicos. |
| `version` | `INTEGER` | **DEFAULT 1** | Controle de versão. |
| `active` | `BOOLEAN` | **DEFAULT TRUE** | |

---

## 📢 6. E-MAIL MARKETING HUB (Novo)

### Tabela: `email_configs`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id`, `provider` | `UUID`, `VARCHAR`| **PK**, **NOT NULL** | Configuração do servidor SMTP/API. |
| `host`, `port` | `VARCHAR`, `INT` | | Endereço e porta do servidor. |
| `username`, `password`| `VARCHAR` | | Credenciais de autenticação. |
| `active` | `BOOLEAN` | **DEFAULT TRUE** | |

### Tabela: `email_templates`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id`, `name` | `UUID`, `VARCHAR`| **PK**, **NOT NULL** | Identificador do template. |
| `subject`, `content`| `VARCHAR`, `TEXT` | **NOT NULL** | Assunto e corpo (HTML). |
| `type` | `VARCHAR(50)` | | Ex: `ORDER_CONFIRMATION`. |

### Tabela: `email_campaigns`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id`, `name` | `UUID`, `VARCHAR`| **PK**, **NOT NULL** | Campanha de disparo em massa. |
| `status` | `VARCHAR(50)` | **DEFAULT 'PENDING'**| `PENDING`, `SENT`, `FAILED`. |
| `audience` | `VARCHAR(255)` | | Segmento de clientes alvo. |

### Tabela: `newsletter_subscribers`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id`, `email` | `UUID`, `VARCHAR`| **PK**, **UNIQUE** | Inscritos na newsletter. |
| `active` | `BOOLEAN` | **DEFAULT TRUE** | Status da inscrição. |
| `subscribed_at` | `TIMESTAMP` | **DEFAULT NOW()** | |

---

## 📦 7. INVENTÁRIO E LOGÍSTICA (Novo)

### Tabela: `inventory_movements`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `product_id` | `UUID` | **FK** (`products.id`) **CASCADE** | Produto afetado. |
| `variant_id` | `UUID` | **FK** (`product_variants.id`) | SKU afetado. |
| `quantity` | `INTEGER` | **NOT NULL** | Quantidade movimentada. |
| `type` | `VARCHAR(100)` | **NOT NULL** | Tipo: `IN`, `OUT`, `ADJUST`. |
| `reason` | `TEXT` | | Motivo detalhado. |
| `reference_id` | `VARCHAR(255)`| | ID do Pedido ou NF. |
| `created_at` | `TIMESTAMP` | **DEFAULT NOW()** | Data do movimento. |

### Tabela: `shipping_providers`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id`, `name` | `UUID`, `VARCHAR`| **PK**, **NOT NULL** | Provedor: Melhor Envio, Correios. |
| `enabled` | `BOOLEAN` | **DEFAULT FALSE** | Status global do provedor. |
| `config` | `JSONB` | | Credenciais e APIs específicas. |

---

## 🤝 8. MARKETPLACE E INTEGRAÇÕES (Novo)

### Tabela: `marketplace_integrations`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `marketplace` | `VARCHAR(50)` | **NOT NULL** | `MERCADO_LIVRE`, `TIKTOK`, `SHOPEE`. |
| `external_user_id` | `VARCHAR(255)`| | ID na plataforma externa. |
| `access_token` | `TEXT` | | Token de API (Oauth). |
| `refresh_token` | `TEXT` | | Token para renovação automática. |
| `expires_at` | `TIMESTAMP` | | Data de expiração do acesso. |

### Tabela: `product_marketplaces`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `product_id` | `UUID` | **FK** (`products.id`) | Produto interno vinculado. |
| `external_id` | `VARCHAR(255)`| | ID do anúncio no marketplace. |
| `status` | `VARCHAR(50)` | | `ACTIVE`, `PAUSED`, `CLOSED`. |

---

## 📊 9. ANALYTICS E RETENÇÃO (Novo)

### Tabela: `analytics_events`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `event_type` | `VARCHAR(100)`| **NOT NULL** | `VIEW_PRODUCT`, `ADD_TO_CART`, etc. |
| `session_id` | `VARCHAR(255)`| | Rastreio de sessão anônima. |
| `timestamp` | `TIMESTAMP` | **DEFAULT NOW()** | |

### Tabela: `product_favorites`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `user_id` | `UUID` | **FK**, **PK** | Usuário que favoritou. |
| `product_id` | `UUID` | **FK**, **PK** | Produto favorito. |

### Tabela: `abandoned_cart_configs`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id`, `delay_hours` | `UUID`, `INT` | | Tempo para considerar abandono. |
| `active` | `BOOLEAN` | | Status da automação de recuperação. |

---

## 🎭 10. INTERAÇÕES E REVIEWS (Atualizado)

### Tabela: `reviews`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `product_id` | `UUID` | **FK** (`products.id`) **CASCADE** | |
| `rating` | `INTEGER` | **NOT NULL** (1-5) | Estrelas enviadas. |
| `comment` | `VARCHAR(300)` | | Texto da avaliação. |
| `status` | `VARCHAR(20)` | **DEFAULT 'PENDING'**| Moderação: PENDING, APPROVED, REJECTED. |

### Tabela: `product_questions`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `user_id` | `UUID` | **FK** (`users.id`) | |
| `product_id` | `UUID` | **FK** (`products.id`) **CASCADE** | |
| `question` | `TEXT` | **NOT NULL** | Pergunta do cliente. |
| `answer` | `TEXT` | | Resposta do administrador. |

---

## 🛡️ 11. AUDITORIA E LOGS

### Tabela: `audit_logs`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `action` | `VARCHAR(50)` | **NOT NULL** | `CREATE`, `UPDATE`, `DELETE`, `LOGIN`.|
| `resource` | `VARCHAR(50)` | **NOT NULL** | Entidade afetada. |
| `performed_by`| `VARCHAR(255)` | | Usuário responsável pela ação. |
| `timestamp` | `TIMESTAMP` | **NOT NULL** | Cronologia da auditoria. |

---

## 🔄 12. ASSINATURAS E RECURRÊNCIA (Novo)

### Tabela: `subscription_plans`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id`, `name` | `UUID`, `VARCHAR`| **PK**, **NOT NULL** | Nomes: Bronze, Prata, Ouro. |
| `base_price` | `NUMERIC(10,2)` | | Valor da mensalidade. |
| `is_coupon_pack`| `BOOLEAN` | | Concede cupons mensais. |

### Tabela: `subscriptions`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id`, `user_id` | `UUID` | **PK**, **FK** | Vínculo entre usuário e plano. |
| `plan_id`, `status`| `UUID`, `VARCHAR`| **FK** | Status: `ACTIVE`, `CANCELLED`. |
| `next_billing_at`| `TIMESTAMP` | **NOT NULL** | Data da renovação. |

### Tabela: `subscription_items`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id`, `variant_id`| `UUID` | **PK**, **FK** | Kits de produtos recorrentes. |
| `quantity` | `INTEGER` | | |

---

## 🛠️ 13. TABELAS AUXILIARES E FEATURES (Novo)

### Tabela: `feature_flags`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `name`, `active` | `VARCHAR`, `BOOL` | **PK**, **NOT NULL** | Alternância de funcionalidades. |

### Tabela: `coupon_products`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `coupon_id` | `UUID` | **FK**, **PK** | Restrição de cupom por produto. |
| `product_id` | `UUID` | **FK**, **PK** | |

### Tabela: `media_assets`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id`, `url` | `UUID`, `VARCHAR`| **PK** | Armazenamento central de mídias.|
| `folder` | `VARCHAR(100)` | | Ex: `banners`, `profiles`. |

## 📝 14. BLOG E CONTEÚDO (V37-V41)

### Tabela: `blog_categories`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `name` | `VARCHAR(100)` | **NOT NULL** | Nome da categoria de blog. |
| `slug` | `VARCHAR(100)` | **UNIQUE**, **NOT NULL** | URL Amigável. |
| `parent_id`| `UUID` | **FK** (`blog_categories.id`) | Hierarquia de categorias. |
| `active` | `BOOLEAN` | **DEFAULT TRUE** | Status da categoria. |

### Tabela: `blog_posts`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `title` | `VARCHAR(255)` | **NOT NULL** | Título do artigo. |
| `slug` | `VARCHAR(255)` | **UNIQUE**, **NOT NULL** | URL Amigável. |
| `content` | `TEXT` | **NOT NULL** | Corpo do artigo (HTML/RichText). |
| `cover_image_url`| `VARCHAR(512)` | | Imagem de capa (V38). |
| `video_url`| `VARCHAR(255)` | | Vídeo em destaque (YouTube). |
| `category_id`| `UUID` | **FK** (`blog_categories.id`) | Categoria vinculada. |
| `product_id`| `UUID` | **FK** (`products.id`) | Produto fixo relacionado. |
| `active` | `BOOLEAN` | **DEFAULT TRUE** | Status do post. |

### Tabela: `blog_post_products`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `post_id` | `UUID` | **FK** (`blog_posts.id`) **CASCADE** | Artigo relacionado. |
| `product_id`| `UUID` | **FK** (`products.id`) **CASCADE** | Produto citado no texto. |
| `position` | `INTEGER` | **DEFAULT 0** | Ordem no carrossel de citados. |

### Tabela: `blog_comments`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `post_id` | `UUID` | **FK** (`blog_posts.id`) **CASCADE** | Artigo comentado. |
| `user_id` | `UUID` | **FK** (`users.id`) **CASCADE** | Autor do comentário. |
| `content` | `TEXT` | **NOT NULL** | Texto do comentário. |
| `status` | `VARCHAR(20)` | **DEFAULT 'PENDING'**| Moderação: PENDING, APPROVED, REJECTED. |
| `reply` | `TEXT` | | **Resposta oficial do Ateliê** (V40). |
| `replied_at`| `TIMESTAMP` | | Data da resposta oficial (V40). |


---

## 🛡️ 15. GESTÃO DE EQUIPE E NOTIFICAÇÕES (V43)

### Tabela: `staff_notification_configs`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `user_id` | `UUID` | **FK** (`users.id`) **CASCADE** | Usuário da equipe. |
| `notification_type`| `VARCHAR(50)` | **NOT NULL** | `ORDER_PLACED`, `ORDER_CANCELLED`, etc. |
| `enabled` | `BOOLEAN` | **DEFAULT FALSE** | Status do alerta. |
| `created_at` | `TIMESTAMP` | **DEFAULT NOW()** | |
| `updated_at` | `TIMESTAMP` | **DEFAULT NOW()** | |

---
### Tabela: `affiliates`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | ID do Afiliado. |
| `user_id` | `UUID` | **FK** (`users.id`) | Usuário vinculado. |
| `name` | `VARCHAR(255)` | **NOT NULL** | Nome do Afiliado. |
| `email` | `VARCHAR(255)` | **NOT NULL** | Email do Afiliado. |
| `status` | `VARCHAR(50)` | **NOT NULL** | `PENDING`, `APPROVED`, etc. |
| `code` | `VARCHAR(100)` | **UNIQUE** | Cupom de indicação. |
| `commission_rate` | `DECIMAL(5,2)` | | % de comissão. |
| `bank_code` | `VARCHAR(20)` | | Dados bancários. |
| `pix_key` | `VARCHAR(255)` | | Chave PIX. |

### Tabela: `affiliate_commissions`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | ID da Comissão. |
| `affiliate_id` | `UUID` | **FK** (`affiliates.id`) | Afiliado beneficiário. |
| `order_id` | `UUID` | **FK** (`orders.id`) | Pedido originador. |
| `value` | `DECIMAL(19,2)` | | Valor da comissão. |
| `status` | `VARCHAR(50)` | | `PENDING`, `APPROVED`, etc. |

---

### Tabela: `saved_cards`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK**, `DEFAULT gen_random_uuid()` | ID Único. |
| `user_id` | `UUID` | **FK** (`users.id`) **CASCADE** | Dono do cartão. |
| `gateway_card_id` | `VARCHAR(100)` | **NOT NULL**, **UNIQUE** (`user_id`) | ID do cartão no gateway (Mercado Pago). |
| `last_four_digits` | `VARCHAR(4)` | | Últimos 4 dígitos. |
| `payment_method_id` | `VARCHAR(50)` | | Bandeira (ex: `visa`, `elo`). |
| `issuer_name` | `VARCHAR(255)` | | Nome do emissor. |
| `expiration_month` | `INTEGER` | | Mês de expiração. |
| `expiration_year` | `INTEGER` | | Ano de expiração. |
| `created_at` | `TIMESTAMP` | **DEFAULT NOW()** | Data criação. |
| `updated_at` | `TIMESTAMP` | **DEFAULT NOW()** | Data atualização. |

> Filtra cartões herdados de outras integrações do MP: só cartões com registro nesta tabela aparecem na listagem do sistema.

---
## 💰 16. FINANCEIRO, ESTOQUE AVULSO, PRECIFICAÇÃO E INSUMOS (V17/V18)

### Tabela: `sales_origins` (V17)
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `name` | `VARCHAR(60)` | **NOT NULL**, **UNIQUE** | FEIRA, MERCADO LIVRE, INSTAGRAM, WHATSAPP, SITE, OUTRO |
| `active` | `BOOLEAN` | **NOT NULL**, **DEFAULT TRUE** | |
| `created_at` / `updated_at` | `TIMESTAMPTZ` | **DEFAULT NOW()** | |

### Tabela: `manual_sales` (V17)
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `sale_date` | `DATE` | **NOT NULL** | Data da venda (fuso America/Sao_Paulo). |
| `quantity` | `INTEGER` | **NOT NULL**, **CHECK > 0** | |
| `variant_id` | `UUID` | **FK** (`product_variants.id`) **SET NULL** | Nulo = produto externo. |
| `product_title` | `VARCHAR(200)` | **NOT NULL** | Snapshot do momento da venda. |
| `product_sku` / `variant_label` / `product_image_url` | `VARCHAR` | | Snapshot do catálogo. |
| `unit_price` / `gross_value` | `NUMERIC(12,2)` | **CHECK >= 0** | |
| `origin_id` | `UUID` | **FK** (`sales_origins.id`), **NOT NULL** | Canal da venda. |
| `margin_percent` | `NUMERIC(5,4)` | **CHECK 0..1** | Margem em fração. |
| `estimated_profit` | `NUMERIC(12,2)` | **NOT NULL** | VGV × margem. |
| `affects_stock` / `stock_applied` | `BOOLEAN` | **DEFAULT TRUE/FALSE** | Controle de baixa e estorno. |
| `created_by` | `VARCHAR(64)` | | Usuário autenticado (texto, sem FK). |

### Tabela: `expenses` (V17)
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `expense_date` | `DATE` | **NOT NULL** | |
| `reason` | `VARCHAR(200)` | **NOT NULL** | |
| `origin_id` | `UUID` | **FK** (`sales_origins.id`), **NOT NULL** | |
| `amount` | `NUMERIC(12,2)` | **CHECK > 0** | |
| `notes` / `created_by` | `VARCHAR` | | |

### Tabela: `finance_settings` (V17)
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | Linha única de parâmetros. |
| `site_margin_percent` | `NUMERIC(5,4)` | **CHECK 0..1** | Margem do site em fração; nula = não configurada. |
| `updated_at` | `TIMESTAMPTZ` | **DEFAULT NOW()** | |

### Tabela: `supplies` (V18)
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `name` | `VARCHAR(120)` | **NOT NULL**, **UNIQUE** | |
| `package_quantity` | `NUMERIC(12,3)` | **CHECK > 0** | Base do custo unitário. |
| `unit` | `VARCHAR(20)` | **NOT NULL** | GRAMA, ML, UNIDADE, LITRO, QUILOGRAMA, CENTIMETRO. |
| `package_price` | `NUMERIC(12,2)` | **CHECK >= 0** | |
| `active` | `BOOLEAN` | **DEFAULT TRUE** | |

### Tabela: `pricing_recipes` (V18)
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `name` | `VARCHAR(160)` | **NOT NULL** | |
| `product_variant_id` | `UUID` | **FK** (`product_variants.id`) **SET NULL** | Vínculo opcional com o catálogo. |
| `margin_percent` / `tax_percent` / `platform_fee_percent` / `loss_percent` | `NUMERIC(5,4)` | **CHECK 0..1** | Percentuais em fração. |
| `labor_cost` / `fixed_cost` / `packaging_cost` / `site_cost` | `NUMERIC(12,2)` | **CHECK >= 0** | Custos diretos. |
| `notes` | `VARCHAR(500)` | | |
| `created_at` / `updated_at` | `TIMESTAMPTZ` | **DEFAULT NOW()** | |

### Tabela: `pricing_recipe_items` (V18)
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `recipe_id` | `UUID` | **FK** (`pricing_recipes.id`) **CASCADE** | |
| `supply_id` | `UUID` | **FK** (`supplies.id`) | |
| `quantity` | `NUMERIC(12,3)` | **CHECK > 0** | Quantidade usada do insumo. |

### Tabela: `stock_items` (V18)
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `name` | `VARCHAR(160)` | **NOT NULL**, **UNIQUE** | Item avulso (não é variante). |
| `unit` | `VARCHAR(20)` | **NOT NULL** | |
| `quantity` | `NUMERIC(12,3)` | **CHECK >= 0** | Saldo atual. |
| `minimum_quantity` | `NUMERIC(12,3)` | **CHECK >= 0** | Alerta de estoque baixo. |

### Tabela: `stock_movements` (V18)
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `stock_item_id` | `UUID` | **FK** (`stock_items.id`) **CASCADE** | |
| `movement_type` | `VARCHAR(20)` | **CHECK IN/OUT/ADJUST** | |
| `quantity` | `NUMERIC(12,3)` | | Delta ou saldo alvo em ADJUST. |
| `reason` | `VARCHAR(200)` | **NOT NULL** | |
| `reference_id` | `VARCHAR(100)` | | Pedido, NF ou inventário. |
| `created_by` | `VARCHAR(64)` | | Usuário autenticado. |
| `created_at` | `TIMESTAMPTZ` | **DEFAULT NOW()** | Índice `(stock_item_id, created_at DESC)`. |

> O estoque das variantes do catálogo continua em `product_variants` + `inventory_movements`; as tabelas acima cobrem apenas itens avulsos e não duplicam o saldo da loja.

---

> [!IMPORTANT]
> **Padronização Global de IDs (UUID)**: A partir da versão V44, todas as tabelas utilizam obrigatoriamente o campo `id` como chave primária do tipo `UUID`. Nomes legados de IDs foram depreciados.
> Este documento reflete 100% das **56 tabelas** mapeadas no sistema. Todas as chaves estrangeiras (FKs) possuem índices para garantia de integridade e performance.

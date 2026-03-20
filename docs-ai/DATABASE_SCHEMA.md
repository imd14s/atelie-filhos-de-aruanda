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

---

## 🛒 3. VENDAS E CARRINHO

### Tabela: `orders`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `user_id` | `UUID` | **FK** (`users.id`) | |
| `status` | `VARCHAR(100)` | **NOT NULL** | Status pedido (V2). |
| `total_amount` | `DECIMAL(19,2)` | **NOT NULL** | Valor final. |
| `shipping_cost` | `DECIMAL(19,2)` | | Frete calculado. |
| `tracking_code` | `VARCHAR(100)` | | Rastreio. |
| `customer_name` | `VARCHAR(255)` | | Nome no ato da compra. |
| `customer_email` | `VARCHAR(255)` | | E-mail no ato da compra. |
| `customer_phone` | `VARCHAR(50)` | | Telefone no ato da compra (V2). |
| `customer_document` | `VARCHAR(255)` | | Documento no ato da compra. |
| `payment_id` | `VARCHAR(255)` | | Ref. Mercado Pago. |

### Tabela: `order_items`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `order_id` | `UUID` | **FK** (`orders.id`) | |
| `variant_id` | `UUID` | **FK** (`product_variants.id`)| Variante vendida. |
| `quantity` | `INTEGER` | **NOT NULL** | |
| `unit_price` | `DECIMAL(19,2)` | **NOT NULL** | Preço fixado. |
| `discount_amount`| `DECIMAL(19,2)` | | Descontos aplicados. |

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
| `usage_limit` | `INTEGER` | | Limite total. |
| `active` | `BOOLEAN` | **DEFAULT TRUE** | |

### Tabela: `coupon_usages`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `coupon_id` | `UUID` | **FK** (`coupons.id`) | |
| `user_id` | `UUID` | | Quem usou. |
| `order_id` | `UUID` | | Em qual pedido. |

---

## 🏠 5. INFRAESTRUTURA E CONFIGURAÇÕES

### Tabela: `system_config`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `config_key` | `VARCHAR(255)` | **PK** | Chave da config. |
| `config_value`| `TEXT` | | Valor simples. |
| `config_json` | `TEXT` | | Config complexa. |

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

### Tabela: `analytics_events`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `event_type` | `VARCHAR(100)`| **NOT NULL** | Tipo (V2). |
| `browser` | `VARCHAR(512)`| | User-agent (V2). |
| `device_type` | `VARCHAR(255)`| | Mobile/Desktop (V2). |
| `timestamp` | `TIMESTAMP` | **DEFAULT NOW()** | |

---

## 🛡️ 6. AUDITORIA E LOGS

### Tabela: `audit_logs`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `action` | `VARCHAR(50)` | **NOT NULL** | Ex: `CREATE`. |
| `resource` | `VARCHAR(50)` | **NOT NULL** | Ex: `PRODUCT`. |
| `resource_id` | `VARCHAR(255)` | | ID do afetado. |
| `performed_by`| `VARCHAR(255)` | | Quem fez. |
| `timestamp` | `TIMESTAMP` | **NOT NULL** | Quando. |

---

## 🎭 7. INTERAÇÕES E REVIEWS

### Tabela: `reviews`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `product_id` | `UUID` | **FK** (`products.id`) | |
| `user_id` | `UUID` | **FK** (`users.id`) | |
| `rating` | `INTEGER` | **NOT NULL** (1-5) | Avaliação. |
| `comment` | `VARCHAR(300)` | | Texto. |
| `status` | `VARCHAR(20)` | **DEFAULT 'PENDING'**| Moderação. |

### Tabela: `product_questions`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id`, `user_id` | `UUID` | **PK**, **FK** | |
| `product_id` | `UUID` | **FK** | |
| `question` | `TEXT` | **NOT NULL** | |
| `answer` | `TEXT` | | Resposta admin. |
| `status` | `VARCHAR(20)` | **DEFAULT 'PENDING'**| |

---

## 🔄 8. ASSINATURAS (SUBSCRIPTIONS)

### Tabela: `subscription_plans`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id`, `name` | `UUID`, `VARCHAR` | **PK**, **NOT NULL** | |
| `base_price` | `NUMERIC(10,2)` | | Valor periódico. |
| `is_coupon_pack`| `BOOLEAN` | | Dá cupons mensais. |
| `active` | `BOOLEAN` | **DEFAULT TRUE** | |

### Tabela: `subscriptions`
| Campo | Tipo | Constraints | Uso / Observações |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | **PK** | |
| `user_id` | `UUID` | **FK** | Assinante. |
| `plan_id` | `UUID` | **FK** | Plano. |
| `status` | `VARCHAR(50)` | **DEFAULT 'ACTIVE'**| |
| `next_billing_at`| `TIMESTAMP` | **NOT NULL**| Próxima cobrança. |

---
> [!NOTE]
> Este documento reflete 100% das tabelas mapeadas no sistema até a migração V29.

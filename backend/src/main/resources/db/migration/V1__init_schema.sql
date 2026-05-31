-- =============================================================================
-- V1__init_schema.sql
-- SCHEMA CONSOLIDADO V1-V72 + V2-V5 (incrementais absorvidas)
--
-- Reset de baseline: este arquivo substitui todo o histórico anterior de
-- migrations e representa o estado atual completo do schema, incluindo:
--   - Schema base (V1-V72 originais, já com V61 corretiva)
--   - Tabela webhook_processed_events (ex-V2)
--   - Coluna orders.paid_amount (ex-V3)
--   - Colunas order_items.color / order_items.size (ex-V4)
--   - Coluna orders.shipping_service_name (ex-V5)
--
-- Para aplicar: dropar o banco e reiniciar o backend — o Flyway recriará
-- tudo a partir desta única migration. Próxima migration = V2.
-- =============================================================================


--
-- Name: pgcrypto; Type: EXTENSION; Schema: -; Owner: -
--

CREATE EXTENSION IF NOT EXISTS pgcrypto WITH SCHEMA public;


--
-- Name: EXTENSION pgcrypto; Type: COMMENT; Schema: -; Owner: -
--

COMMENT ON EXTENSION pgcrypto IS 'cryptographic functions';




--
-- Name: abandoned_cart_configs; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.abandoned_cart_configs (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    active boolean DEFAULT false NOT NULL,
    enabled boolean DEFAULT false,
    wait_time_minutes integer DEFAULT 60 NOT NULL,
    email_template_id uuid,
    max_reminders integer DEFAULT 1 NOT NULL,
    coupon_id uuid,
    triggers json,
    metadata json,
    updated_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: affiliate_commissions; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.affiliate_commissions (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    affiliate_id uuid NOT NULL,
    order_id uuid NOT NULL,
    value numeric(19,2) NOT NULL,
    status character varying(20) DEFAULT 'PENDING'::character varying NOT NULL,
    available_at timestamp without time zone,
    paid_at timestamp without time zone,
    cancelled_at timestamp without time zone,
    cancellation_reason text,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_commission_status CHECK (((status)::text = ANY ((ARRAY['PENDING'::character varying, 'AVAILABLE'::character varying, 'PAID'::character varying, 'CANCELLED'::character varying])::text[]))),
    CONSTRAINT chk_commission_value CHECK ((value >= (0)::numeric))
);


--
-- Name: TABLE affiliate_commissions; Type: COMMENT; Schema: public; Owner: -
--

COMMENT ON TABLE public.affiliate_commissions IS 'Registro de comissões geradas por vendas de afiliados.';


--
-- Name: affiliate_coupons; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.affiliate_coupons (
id uuid DEFAULT gen_random_uuid() NOT NULL,
affiliate_id uuid NOT NULL,
code character varying(100) NOT NULL,
discount_percentage numeric(5,2) DEFAULT 5.00 NOT NULL,
active boolean DEFAULT true NOT NULL,
used_count integer DEFAULT 0 NOT NULL,
usage_limit_per_user integer,
created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
updated_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
CONSTRAINT chk_discount_percentage CHECK (((discount_percentage >= (0)::numeric) AND (discount_percentage <= (5)::numeric)))
);


--
-- Name: TABLE affiliate_coupons; Type: COMMENT; Schema: public; Owner: -
--

COMMENT ON TABLE public.affiliate_coupons IS 'Cupons exclusivos de afiliados. Tabela autossuficiente — não depende da tabela coupons.';


--
-- Name: affiliate_coupon_usages; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.affiliate_coupon_usages (
id uuid DEFAULT gen_random_uuid() NOT NULL,
affiliate_coupon_id uuid NOT NULL,
user_id uuid NOT NULL,
order_id uuid NOT NULL,
used_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: affiliate_support_messages; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.affiliate_support_messages (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    affiliate_id uuid NOT NULL,
    message text NOT NULL,
    response text,
    status character varying(20) DEFAULT 'PENDING'::character varying NOT NULL,
    responded_at timestamp without time zone,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_support_status CHECK (((status)::text = ANY ((ARRAY['PENDING'::character varying, 'ANSWERED'::character varying, 'CLOSED'::character varying])::text[])))
);


--
-- Name: affiliates; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.affiliates (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    user_id uuid NOT NULL,
    status character varying(20) DEFAULT 'PENDING'::character varying NOT NULL,
    code character varying(20) NOT NULL,
    commission_rate numeric(5,2) DEFAULT 10.00 NOT NULL,
    applied_at timestamp without time zone,
    approved_at timestamp without time zone,
    rejected_at timestamp without time zone,
    suspended_at timestamp without time zone,
    rejection_reason text,
    suspension_reason text,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    bank_code character varying(10),
    bank_agency character varying(20),
    bank_account character varying(30),
    bank_account_type character varying(20),
    pix_key character varying(255),
    name character varying(255) NOT NULL,
    email character varying(255) NOT NULL,
    CONSTRAINT chk_commission_rate CHECK (((commission_rate >= (0)::numeric) AND (commission_rate <= (50)::numeric))),
    CONSTRAINT chk_status CHECK (((status)::text = ANY ((ARRAY['PENDING'::character varying, 'APPROVED'::character varying, 'REJECTED'::character varying, 'SUSPENDED'::character varying])::text[])))
);


--
-- Name: TABLE affiliates; Type: COMMENT; Schema: public; Owner: -
--

COMMENT ON TABLE public.affiliates IS 'Tabela que armazena os perfis de Afiliados do programa de parcerias.';


--
-- Name: COLUMN affiliates.bank_code; Type: COMMENT; Schema: public; Owner: -
--

COMMENT ON COLUMN public.affiliates.bank_code IS 'Código do banco (ex: 001 para BB, 237 para Bradesco)';


--
-- Name: COLUMN affiliates.bank_agency; Type: COMMENT; Schema: public; Owner: -
--

COMMENT ON COLUMN public.affiliates.bank_agency IS 'Número da agência bancária';


--
-- Name: COLUMN affiliates.bank_account; Type: COMMENT; Schema: public; Owner: -
--

COMMENT ON COLUMN public.affiliates.bank_account IS 'Número da conta com dígito';


--
-- Name: COLUMN affiliates.bank_account_type; Type: COMMENT; Schema: public; Owner: -
--

COMMENT ON COLUMN public.affiliates.bank_account_type IS 'Tipo de conta (CHECKING, SAVINGS)';


--
-- Name: COLUMN affiliates.pix_key; Type: COMMENT; Schema: public; Owner: -
--

COMMENT ON COLUMN public.affiliates.pix_key IS 'Chave PIX principal para pagamentos';


--
-- Name: COLUMN affiliates.name; Type: COMMENT; Schema: public; Owner: -
--

COMMENT ON COLUMN public.affiliates.name IS 'Nome do afiliado para exibição';


--
-- Name: COLUMN affiliates.email; Type: COMMENT; Schema: public; Owner: -
--

COMMENT ON COLUMN public.affiliates.email IS 'E-mail do afiliado para contato';


--
-- Name: analytics_events; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.analytics_events (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    event_type character varying(100) NOT NULL,
    product_id uuid,
    user_id uuid,
    session_id character varying(255),
    device_type character varying(255),
    browser character varying(512),
    country character varying(100),
    state character varying(100),
    city character varying(100),
    metadata jsonb,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    variant_id uuid
);


--
-- Name: audit_logs; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.audit_logs (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    performed_by_user_id character varying(255),
    performed_by_user_name character varying(255),
    performed_by_user_email character varying(255),
    action character varying(255) NOT NULL,
    resource character varying(255) NOT NULL,
    resource_id character varying(255),
    details text,
    ip_address character varying(45),
    tenant_id character varying(255),
    "timestamp" timestamp without time zone DEFAULT now() NOT NULL
);


-- Name: webhook_processed_events; Type: TABLE; Schema: public; Owner: -
-- Idempotency table for external webhook events (e.g. Mercado Pago notifications).
-- Constraint UNIQUE (provider, data_id) lets the database itself reject duplicates
-- atomically; the service code falls back to "already processed" on conflict.

CREATE TABLE public.webhook_processed_events (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    provider character varying(50) NOT NULL,
    data_id character varying(255) NOT NULL,
    request_id character varying(255),
    payload_hash character varying(64),
    result character varying(50),
    processed_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uq_webhook_event UNIQUE (provider, data_id)
);


--
-- Name: blog_categories; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.blog_categories (
    id uuid NOT NULL,
    slug character varying(100) NOT NULL,
    parent_id uuid,
    active boolean DEFAULT true,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    title character varying(255) NOT NULL
);


--
-- Name: blog_comments; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.blog_comments (
    id uuid NOT NULL,
    post_id uuid NOT NULL,
    user_id uuid NOT NULL,
    content text NOT NULL,
    status character varying(20) DEFAULT 'PENDING'::character varying,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    reply text,
    replied_at timestamp without time zone
);


--
-- Name: blog_post_products; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.blog_post_products (
    id uuid NOT NULL,
    post_id uuid NOT NULL,
    product_id uuid NOT NULL,
    "position" integer DEFAULT 0
);


--
-- Name: blog_posts; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.blog_posts (
    id uuid NOT NULL,
    title character varying(255) NOT NULL,
    slug character varying(255) NOT NULL,
    content text NOT NULL,
    video_url character varying(255),
    category_id uuid NOT NULL,
    product_id uuid,
    active boolean DEFAULT true,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    cover_image_url character varying(500)
);


--
-- Name: cart_items; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.cart_items (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    cart_id uuid NOT NULL,
    product_id uuid NOT NULL,
    variant_id uuid,
    quantity integer NOT NULL,
    added_at timestamp without time zone DEFAULT now(),
    CONSTRAINT cart_items_quantity_check CHECK ((quantity > 0))
);


--
-- Name: carts; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.carts (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    user_id uuid NOT NULL,
    created_at timestamp without time zone DEFAULT now(),
    updated_at timestamp without time zone DEFAULT now()
);


--
-- Name: categories; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.categories (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    name character varying(255) NOT NULL,
    slug character varying(255),
    description text,
    active boolean DEFAULT true NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: configuracoes_ia; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.configuracoes_ia (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    nome_ia character varying(255) NOT NULL,
    pre_prompt text,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: coupon_products; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.coupon_products (
    coupon_id uuid NOT NULL,
    product_id uuid NOT NULL
);


--
-- Name: coupon_usages; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.coupon_usages (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    coupon_id uuid NOT NULL,
    user_id uuid NOT NULL,
    order_id uuid NOT NULL,
    used_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: coupons; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.coupons (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    code character varying(100) NOT NULL,
    type character varying(50) NOT NULL,
    value numeric(38,2) NOT NULL,
    start_date timestamp without time zone,
    end_date timestamp without time zone,
    usage_limit integer,
    usage_limit_per_user integer,
    min_purchase_value numeric(38,2),
    owner_id uuid,
    used_count integer DEFAULT 0,
    active boolean DEFAULT true NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
    is_public boolean,
    requires_subscription boolean,
    CONSTRAINT chk_coupon_percentage_value
        CHECK (type <> 'PERCENTAGE' OR (value > 0 AND value <= 25)),
    CONSTRAINT chk_coupon_fixed_value
        CHECK (type <> 'FIXED' OR (value > 0 AND value <= 15))
);


--
-- Name: customer_messages; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.customer_messages (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    name character varying(255) NOT NULL,
    email character varying(255) NOT NULL,
    subject character varying(255) NOT NULL,
    message text NOT NULL,
    reply text,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    replied_at timestamp without time zone,
    replied boolean DEFAULT false NOT NULL
);


--
-- Name: email_campaigns; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.email_campaigns (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    name character varying(255) NOT NULL,
    subject character varying(255) NOT NULL,
    content text NOT NULL,
    status character varying(50) DEFAULT 'PENDING'::character varying NOT NULL,
    total_recipients integer DEFAULT 0,
    sent_count integer DEFAULT 0,
    audience character varying(255),
    signature_id uuid,
    scheduled_at timestamp without time zone,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: email_configs; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.email_configs (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    mail_host character varying(255) NOT NULL,
    mail_port integer NOT NULL,
    mail_sender_address character varying(255) NOT NULL,
    mail_sender_name character varying(255) NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: email_queue; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.email_queue (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    recipient character varying(255) NOT NULL,
    subject character varying(255) NOT NULL,
    content text NOT NULL,
    priority character varying(20) NOT NULL,
    status character varying(20) NOT NULL,
    type character varying(50),
    scheduled_at timestamp without time zone,
    sent_at timestamp without time zone,
    last_attempt_at timestamp without time zone,
    retry_count integer DEFAULT 0,
    last_error text,
    campaign_id uuid,
    signature_id uuid,
    created_at timestamp without time zone DEFAULT now()
);


--
-- Name: email_signatures; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.email_signatures (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    owner_name character varying(255),
    role character varying(255),
    store_name character varying(255),
    whatsapp character varying(255),
    email character varying(255),
    store_url character varying(255),
    logo_url text,
    motto character varying(255),
    is_default boolean DEFAULT false,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    title character varying(255) NOT NULL,
    updated_at timestamp(6) without time zone
);


--
-- Name: email_templates; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.email_templates (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    slug character varying(100),
    name character varying(255) NOT NULL,
    subject character varying(255) NOT NULL,
    content text NOT NULL,
    signature_id uuid,
    automation_type character varying(50),
    automation_description text,
    is_active boolean DEFAULT true,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: feature_flags; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.feature_flags (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    key character varying(255) NOT NULL,
    flag_key character varying(255),
    description character varying(512),
    active boolean DEFAULT false NOT NULL,
    enabled boolean DEFAULT false,
    value_json text,
    updated_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: fiscal_integrations; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.fiscal_integrations (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    provider_name character varying(50) NOT NULL,
    api_url character varying(255),
    settings_json json DEFAULT '{}'::json,
    active boolean DEFAULT false NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: inventory_movements; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.inventory_movements (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    product_id uuid NOT NULL,
    variant_id uuid,
    quantity integer NOT NULL,
    reason text,
    reference_id character varying(255),
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    movement_type character varying(255) NOT NULL,
    CONSTRAINT inventory_movements_movement_type_check CHECK (((movement_type)::text = ANY ((ARRAY['IN'::character varying, 'OUT'::character varying, 'RESERVED'::character varying])::text[])))
);


--
-- Name: media_assets; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.media_assets (
    id bigint NOT NULL,
    type character varying(16) NOT NULL,
    storage_key character varying(512) NOT NULL,
    original_filename character varying(255),
    mime_type character varying(128) NOT NULL,
    size_bytes bigint NOT NULL,
    checksum_sha256 character varying(64),
    is_public boolean DEFAULT true NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: media_assets_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.media_assets_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: media_assets_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.media_assets_id_seq OWNED BY public.media_assets.id;


--
-- Name: newsletter_subscribers; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.newsletter_subscribers (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    email character varying(255) NOT NULL,
    email_verified boolean DEFAULT false NOT NULL,
    verification_token character varying(255),
    active boolean DEFAULT true NOT NULL,
    subscribed_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: order_items; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.order_items (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    order_id uuid NOT NULL,
    product_name character varying(255) NOT NULL,
    product_sku character varying(255),
    product_image_url character varying(512),
    product_id uuid,
    variant_id uuid,
    quantity integer NOT NULL,
  unit_price numeric(38,2) NOT NULL,
  total_price numeric(38,2) NOT NULL,
  discount numeric(38,2),
  color character varying(50),
  size character varying(50)
);


--
-- Name: orders; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.orders (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    user_id uuid,
    customer_name character varying(255),
    customer_email character varying(255),
    customer_phone character varying(50),
    customer_document character varying(255),
    status character varying(100) NOT NULL,
    total_amount numeric(38,2) NOT NULL,
    payment_method character varying(100),
    discount numeric(38,2),
    source character varying(255),
    external_id character varying(255),
    utm_source character varying(255),
    utm_medium character varying(255),
    utm_campaign character varying(255),
    shipping_street character varying(255),
    shipping_number character varying(128),
    shipping_complement character varying(255),
    shipping_neighborhood character varying(255),
    shipping_city character varying(255),
    shipping_state character varying(2),
    shipping_zip_code character varying(10),
    shipping_cost numeric(38,2),
    shipping_provider character varying(255),
    shipping_service_id character varying(255),
    label_url_me character varying(512),
    label_url_custom character varying(512),
    invoice_url character varying(512),
    tracking_code character varying(100),
    shipping_id_external character varying(255),
    document_expiry_date timestamp without time zone,
    cancel_reason character varying(500),
    payment_external_id character varying(255),
    refund_id character varying(255),
    reverse_tracking_code character varying(100),
    installments integer,
    coupon_code character varying(100),
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
  customer_document_encrypted text,
  order_number character varying(255),
  paid_amount numeric(19,2),
  shipping_service_name character varying(255)
);


--
-- Name: product_favorites; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.product_favorites (
    user_id uuid NOT NULL,
    product_id uuid NOT NULL,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    variant_id uuid DEFAULT '00000000-0000-0000-0000-000000000000'::uuid NOT NULL
);


--
-- Name: product_media; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.product_media (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    product_id uuid NOT NULL,
    variant_id uuid,
    url character varying(512) NOT NULL,
    type character varying(100) DEFAULT 'IMAGE'::character varying NOT NULL,
    is_cover boolean DEFAULT false NOT NULL,
    sort_order integer DEFAULT 0 NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: product_questions; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.product_questions (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    user_id uuid NOT NULL,
    product_id uuid NOT NULL,
    question text NOT NULL,
    answer text,
    status character varying(20) DEFAULT 'PENDING'::character varying NOT NULL,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    answered_at timestamp without time zone
);


--
-- Name: product_subscriptions; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.product_subscriptions (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    user_id uuid NOT NULL,
    product_id uuid NOT NULL,
    frequency_days integer NOT NULL,
    next_delivery date NOT NULL,
    status character varying(50) DEFAULT 'ACTIVE'::character varying NOT NULL,
    price numeric(38,2) NOT NULL,
    created_at timestamp without time zone DEFAULT now(),
    updated_at timestamp without time zone DEFAULT now()
);


--
-- Name: product_variants; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.product_variants (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    product_id uuid NOT NULL,
    sku character varying(255) NOT NULL,
    gtin character varying(255),
    name character varying(255),
    description text,
    price numeric(38,2),
    original_price numeric(38,2),
    stock integer DEFAULT 0 NOT NULL,
    weight numeric(38,2),
    height numeric(38,2),
    width numeric(38,2),
    length numeric(38,2),
    color character varying(255),
    size character varying(255),
    is_main boolean DEFAULT false NOT NULL,
    active boolean DEFAULT true NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
    slug character varying(255),
    last_notified_price numeric(38,2),
    title character varying(255)
);


--
-- Name: product_view_history; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.product_view_history (
    user_id uuid NOT NULL,
    product_id uuid NOT NULL,
    viewed_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP
);


--
-- Name: products; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.products (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    category_id uuid,
    active boolean DEFAULT true NOT NULL,
    alert_enabled boolean DEFAULT false NOT NULL,
    parent_variant_id uuid,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
    last_notified_price numeric(38,2)
);


--
-- Name: review_media; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.review_media (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    review_id uuid NOT NULL,
    url character varying(512) NOT NULL,
    type character varying(100) DEFAULT 'IMAGE'::character varying NOT NULL,
    created_at timestamp without time zone DEFAULT now()
);


--
-- Name: reviews; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.reviews (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    product_id uuid NOT NULL,
    user_id uuid,
    order_id uuid,
    rating integer NOT NULL,
    comment character varying(300),
    reply text,
    status character varying(20) DEFAULT 'PENDING'::character varying NOT NULL,
    ai_moderation_score numeric(38,2),
    user_name character varying(255),
    user_email character varying(255),
    product_name character varying(255),
    product_sku character varying(255),
    product_image_url character varying(512),
    is_anonymous boolean DEFAULT false NOT NULL,
    active boolean DEFAULT false NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    user_photo_url character varying(512),
    CONSTRAINT reviews_rating_check CHECK (((rating >= 1) AND (rating <= 5)))
);


--
-- Name: service_provider_configs; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.service_provider_configs (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    provider_id uuid,
    environment character varying(20) NOT NULL,
    config_json json NOT NULL,
    version integer DEFAULT 1 NOT NULL,
    active boolean DEFAULT true NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: service_providers; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.service_providers (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    service_type character varying(40) NOT NULL,
    code character varying(80) NOT NULL,
    name character varying(160) NOT NULL,
    description character varying(512),
    enabled boolean DEFAULT true NOT NULL,
    priority integer DEFAULT 0 NOT NULL,
    driver_key character varying(160) NOT NULL,
    health_enabled boolean DEFAULT true NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: service_routing_rules; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.service_routing_rules (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    service_type character varying(40) NOT NULL,
    provider_code character varying(80) NOT NULL,
    enabled boolean DEFAULT true NOT NULL,
    priority integer DEFAULT 0 NOT NULL,
    match_json jsonb DEFAULT '{}'::jsonb NOT NULL,
    behavior_json jsonb,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
    rule_id uuid NOT NULL
);


--
-- Name: shipping_providers; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.shipping_providers (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    name character varying(255),
    enabled boolean DEFAULT false,
    config jsonb,
    rules jsonb,
    headers jsonb,
    created_at timestamp without time zone DEFAULT now(),
    updated_at timestamp without time zone DEFAULT now()
);


--
-- Name: staff_notification_configs; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.staff_notification_configs (
    id uuid NOT NULL,
    user_id uuid NOT NULL,
    event_type character varying(50) NOT NULL,
    enabled boolean DEFAULT true,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP
);


--
-- Name: subscription_address_history; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.subscription_address_history (
    id uuid NOT NULL,
    address_id uuid NOT NULL,
    cep character varying(255) NOT NULL,
    city character varying(255),
    is_current boolean,
    state character varying(255),
    street character varying(255),
    subscription_id uuid NOT NULL,
    used_at timestamp(6) without time zone NOT NULL
);


--
-- Name: subscription_coupons; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.subscription_coupons (
    id uuid NOT NULL,
    active boolean NOT NULL,
    code character varying(255) NOT NULL,
    created_at timestamp(6) without time zone,
    discount_fixed numeric(38,2),
    discount_percentage numeric(38,2),
    expires_at timestamp(6) without time zone,
    max_usage_count integer,
    usage_count integer,
    used_at timestamp(6) without time zone,
    validity_days integer,
    subscription_id uuid NOT NULL
);


--
-- Name: subscription_customizations; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.subscription_customizations (
    id uuid NOT NULL,
    base_price numeric(38,2),
    calculated_total numeric(38,2),
    created_at timestamp(6) without time zone,
    discount_amount numeric(38,2),
    frequency character varying(255),
    notes character varying(255),
    quantity integer,
    selected_product_ids text,
    shipping_cost numeric(38,2),
    status character varying(255),
    updated_at timestamp(6) without time zone,
    plan_id uuid NOT NULL,
    template_id uuid NOT NULL,
    user_id uuid NOT NULL,
    CONSTRAINT subscription_customizations_status_check CHECK (((status)::text = ANY ((ARRAY['DRAFT'::character varying, 'CONFIRMED'::character varying, 'ACTIVE'::character varying, 'CANCELLED'::character varying])::text[])))
);


--
-- Name: subscription_frequency_rules; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.subscription_frequency_rules (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    plan_id uuid NOT NULL,
    frequency character varying(255) NOT NULL,
    discount_percentage numeric(38,2)
);


--
-- Name: subscription_items; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.subscription_items (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    subscription_id uuid NOT NULL,
    product_id uuid NOT NULL,
    variant_id uuid,
    quantity integer NOT NULL,
    unit_price numeric(38,2) NOT NULL
);


--
-- Name: subscription_plan_products; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.subscription_plan_products (
    plan_id uuid NOT NULL,
    product_id uuid NOT NULL,
    quantity integer DEFAULT 1 NOT NULL,
    price numeric(38,2)
);


--
-- Name: subscription_plan_templates; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.subscription_plan_templates (
    id uuid NOT NULL,
    active boolean NOT NULL,
    allow_customization boolean,
    available_frequencies text,
    base_price numeric(38,2),
    created_at timestamp(6) without time zone,
    description character varying(255),
    max_products integer,
    min_products integer,
    pre_selected_product_ids text,
    require_approval boolean,
    updated_at timestamp(6) without time zone,
    plan_id uuid NOT NULL
);


--
-- Name: subscription_plans; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.subscription_plans (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    type character varying(255) NOT NULL,
    name character varying(255) NOT NULL,
    description text,
    detailed_description text,
    image_url character varying(500),
    base_price numeric(38,2),
    min_products integer DEFAULT 1,
    max_products integer DEFAULT 10,
    is_coupon_pack boolean DEFAULT false,
    coupon_bundle_count integer DEFAULT 0,
    coupon_discount_percentage numeric(38,2) DEFAULT 0,
    coupon_validity_days integer DEFAULT 0,
    active boolean DEFAULT true NOT NULL,
    created_at timestamp without time zone DEFAULT now(),
    updated_at timestamp without time zone DEFAULT now(),
    content_type character varying(255)
);


--
-- Name: subscription_shipping_configs; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.subscription_shipping_configs (
    id uuid NOT NULL,
    admin_pays_shipping boolean,
    created_at timestamp(6) without time zone,
    estimated_delivery_days integer,
    include_in_total boolean,
    label_url character varying(255),
    shipping_cost numeric(38,2),
    shipping_provider character varying(255),
    shipping_service_id character varying(255),
    tracking_code character varying(255),
    updated_at timestamp(6) without time zone,
    subscription_id uuid NOT NULL
);


--
-- Name: subscriptions; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.subscriptions (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    user_id uuid NOT NULL,
    plan_id uuid NOT NULL,
    frequency character varying(255) NOT NULL,
    status character varying(50) DEFAULT 'ACTIVE'::character varying NOT NULL,
    total_price numeric(38,2) NOT NULL,
    plan_name character varying(255) NOT NULL,
    next_billing_at timestamp without time zone NOT NULL,
    last_billing_at timestamp without time zone,
    card_token character varying(500),
    shipping_address_id uuid,
    created_at timestamp without time zone DEFAULT now(),
    updated_at timestamp without time zone DEFAULT now(),
    cancel_at_period_end boolean,
    cancelled_at timestamp(6) without time zone,
    current_period_end timestamp(6) without time zone,
    current_period_start timestamp(6) without time zone,
    dynamic_address_id uuid,
    mercado_pago_subscription_id character varying(255),
    payment_status character varying(255),
    use_dynamic_address boolean
);


--
-- Name: system_config; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.system_config (
    config_key character varying(100) NOT NULL,
    config_value text,
    config_json text,
    updated_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: user_addresses; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.user_addresses (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    user_id uuid NOT NULL,
    label character varying(255) NOT NULL,
    street character varying(255) NOT NULL,
    number character varying(128) NOT NULL,
    complement character varying(255),
    neighborhood character varying(255) NOT NULL,
    city character varying(255) NOT NULL,
    state character varying(2) NOT NULL,
    zip_code character varying(10) NOT NULL,
    is_default boolean DEFAULT false,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: users; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.users (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    name character varying(255) NOT NULL,
    email character varying(255) NOT NULL,
    password character varying(255),
    role character varying(20) DEFAULT 'CUSTOMER'::character varying NOT NULL,
    active boolean DEFAULT true NOT NULL,
    email_verified boolean DEFAULT false NOT NULL,
    verification_token character varying(255),
    reset_password_token character varying(255),
    reset_password_expires_at timestamp without time zone,
    mp_customer_id character varying(100),
    photo_url character varying(512),
    google_id character varying(255),
    subscribed_newsletter boolean DEFAULT false,
    cellphone character varying(20),
    document character varying(20),
    document_type character varying(20),
    birth_date date,
    gender character varying(20),
    verification_sent_at timestamp without time zone,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
    document_encrypted text,
    login_attempts integer,
    login_locked_until timestamp(6) without time zone,
    verification_code_attempts integer,
    verification_code_locked_until timestamp(6) without time zone
);


--
-- Name: media_assets id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.media_assets ALTER COLUMN id SET DEFAULT nextval('public.media_assets_id_seq'::regclass);


--
-- Name: abandoned_cart_configs abandoned_cart_configs_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.abandoned_cart_configs
    ADD CONSTRAINT abandoned_cart_configs_pkey PRIMARY KEY (id);


--
-- Name: analytics_events analytics_events_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.analytics_events
    ADD CONSTRAINT analytics_events_pkey PRIMARY KEY (id);


--
-- Name: audit_logs audit_logs_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.audit_logs
    ADD CONSTRAINT audit_logs_pkey PRIMARY KEY (id);


-- Name: webhook_processed_events webhook_processed_events_pkey; Type: CONSTRAINT; Schema: public; Owner: -

ALTER TABLE ONLY public.webhook_processed_events
    ADD CONSTRAINT webhook_processed_events_pkey PRIMARY KEY (id);


--
-- Name: blog_categories blog_categories_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.blog_categories
    ADD CONSTRAINT blog_categories_pkey PRIMARY KEY (id);


--
-- Name: blog_categories blog_categories_slug_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.blog_categories
    ADD CONSTRAINT blog_categories_slug_key UNIQUE (slug);


--
-- Name: blog_comments blog_comments_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.blog_comments
    ADD CONSTRAINT blog_comments_pkey PRIMARY KEY (id);


--
-- Name: blog_post_products blog_post_products_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.blog_post_products
    ADD CONSTRAINT blog_post_products_pkey PRIMARY KEY (id);


--
-- Name: blog_post_products blog_post_products_post_id_product_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.blog_post_products
    ADD CONSTRAINT blog_post_products_post_id_product_id_key UNIQUE (post_id, product_id);


--
-- Name: blog_posts blog_posts_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.blog_posts
    ADD CONSTRAINT blog_posts_pkey PRIMARY KEY (id);


--
-- Name: blog_posts blog_posts_slug_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.blog_posts
    ADD CONSTRAINT blog_posts_slug_key UNIQUE (slug);


--
-- Name: cart_items cart_items_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.cart_items
    ADD CONSTRAINT cart_items_pkey PRIMARY KEY (id);


--
-- Name: carts carts_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.carts
    ADD CONSTRAINT carts_pkey PRIMARY KEY (id);


--
-- Name: carts carts_user_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.carts
    ADD CONSTRAINT carts_user_id_key UNIQUE (user_id);


--
-- Name: categories categories_name_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.categories
    ADD CONSTRAINT categories_name_key UNIQUE (name);


--
-- Name: categories categories_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.categories
    ADD CONSTRAINT categories_pkey PRIMARY KEY (id);


--
-- Name: categories categories_slug_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.categories
    ADD CONSTRAINT categories_slug_key UNIQUE (slug);


--
-- Name: configuracoes_ia configuracoes_ia_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.configuracoes_ia
    ADD CONSTRAINT configuracoes_ia_pkey PRIMARY KEY (id);


--
-- Name: coupon_usages coupon_usages_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.coupon_usages
    ADD CONSTRAINT coupon_usages_pkey PRIMARY KEY (id);


--
-- Name: coupons coupons_code_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.coupons
    ADD CONSTRAINT coupons_code_key UNIQUE (code);


--
-- Name: coupons coupons_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.coupons
    ADD CONSTRAINT coupons_pkey PRIMARY KEY (id);


--
-- Name: affiliate_commissions creator_commissions_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.affiliate_commissions
    ADD CONSTRAINT creator_commissions_pkey PRIMARY KEY (id);


--
-- Name: affiliate_coupons creator_coupons_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.affiliate_coupons
ADD CONSTRAINT creator_coupons_pkey PRIMARY KEY (id);


--
-- Name: affiliate_coupon_usages affiliate_coupon_usages_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.affiliate_coupon_usages
ADD CONSTRAINT affiliate_coupon_usages_pkey PRIMARY KEY (id);


--
-- Name: affiliate_support_messages creator_support_messages_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.affiliate_support_messages
    ADD CONSTRAINT creator_support_messages_pkey PRIMARY KEY (id);


--
-- Name: affiliates creators_code_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.affiliates
    ADD CONSTRAINT creators_code_key UNIQUE (code);


--
-- Name: affiliates creators_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.affiliates
    ADD CONSTRAINT creators_pkey PRIMARY KEY (id);


--
-- Name: customer_messages customer_messages_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.customer_messages
    ADD CONSTRAINT customer_messages_pkey PRIMARY KEY (id);


--
-- Name: email_campaigns email_campaigns_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.email_campaigns
    ADD CONSTRAINT email_campaigns_pkey PRIMARY KEY (id);


--
-- Name: email_configs email_configs_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.email_configs
    ADD CONSTRAINT email_configs_pkey PRIMARY KEY (id);


--
-- Name: email_queue email_queue_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.email_queue
    ADD CONSTRAINT email_queue_pkey PRIMARY KEY (id);


--
-- Name: email_signatures email_signatures_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.email_signatures
    ADD CONSTRAINT email_signatures_pkey PRIMARY KEY (id);


--
-- Name: email_templates email_templates_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.email_templates
    ADD CONSTRAINT email_templates_pkey PRIMARY KEY (id);


--
-- Name: email_templates email_templates_slug_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.email_templates
    ADD CONSTRAINT email_templates_slug_key UNIQUE (slug);


--
-- Name: feature_flags feature_flags_flag_key_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.feature_flags
    ADD CONSTRAINT feature_flags_flag_key_key UNIQUE (flag_key);


--
-- Name: feature_flags feature_flags_key_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.feature_flags
    ADD CONSTRAINT feature_flags_key_key UNIQUE (key);


--
-- Name: feature_flags feature_flags_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.feature_flags
    ADD CONSTRAINT feature_flags_pkey PRIMARY KEY (id);


--
-- Name: fiscal_integrations fiscal_integrations_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.fiscal_integrations
    ADD CONSTRAINT fiscal_integrations_pkey PRIMARY KEY (id);


--
-- Name: fiscal_integrations fiscal_integrations_provider_name_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.fiscal_integrations
    ADD CONSTRAINT fiscal_integrations_provider_name_key UNIQUE (provider_name);


--
-- Name: inventory_movements inventory_movements_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.inventory_movements
    ADD CONSTRAINT inventory_movements_pkey PRIMARY KEY (id);


--
-- Name: media_assets media_assets_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.media_assets
    ADD CONSTRAINT media_assets_pkey PRIMARY KEY (id);


--
-- Name: media_assets media_assets_storage_key_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.media_assets
    ADD CONSTRAINT media_assets_storage_key_key UNIQUE (storage_key);


--
-- Name: newsletter_subscribers newsletter_subscribers_email_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.newsletter_subscribers
    ADD CONSTRAINT newsletter_subscribers_email_key UNIQUE (email);


--
-- Name: newsletter_subscribers newsletter_subscribers_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.newsletter_subscribers
    ADD CONSTRAINT newsletter_subscribers_pkey PRIMARY KEY (id);


--
-- Name: order_items order_items_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.order_items
    ADD CONSTRAINT order_items_pkey PRIMARY KEY (id);


--
-- Name: orders orders_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT orders_pkey PRIMARY KEY (id);


--
-- Name: product_favorites product_favorites_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_favorites
    ADD CONSTRAINT product_favorites_pkey PRIMARY KEY (user_id, product_id, variant_id);


--
-- Name: product_media product_media_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_media
    ADD CONSTRAINT product_media_pkey PRIMARY KEY (id);


--
-- Name: product_questions product_questions_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_questions
    ADD CONSTRAINT product_questions_pkey PRIMARY KEY (id);


--
-- Name: product_subscriptions product_subscriptions_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_subscriptions
    ADD CONSTRAINT product_subscriptions_pkey PRIMARY KEY (id);


--
-- Name: product_variants product_variants_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_variants
    ADD CONSTRAINT product_variants_pkey PRIMARY KEY (id);


--
-- Name: product_variants product_variants_sku_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_variants
    ADD CONSTRAINT product_variants_sku_key UNIQUE (sku);


--
-- Name: product_view_history product_view_history_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_view_history
    ADD CONSTRAINT product_view_history_pkey PRIMARY KEY (user_id, product_id);


--
-- Name: products products_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.products
    ADD CONSTRAINT products_pkey PRIMARY KEY (id);


--
-- Name: review_media review_media_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.review_media
    ADD CONSTRAINT review_media_pkey PRIMARY KEY (id);


--
-- Name: reviews reviews_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reviews
    ADD CONSTRAINT reviews_pkey PRIMARY KEY (id);


--
-- Name: service_provider_configs service_provider_configs_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.service_provider_configs
    ADD CONSTRAINT service_provider_configs_pkey PRIMARY KEY (id);


--
-- Name: service_providers service_providers_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.service_providers
    ADD CONSTRAINT service_providers_pkey PRIMARY KEY (id);


--
-- Name: service_routing_rules service_routing_rules_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.service_routing_rules
    ADD CONSTRAINT service_routing_rules_pkey PRIMARY KEY (id);


--
-- Name: shipping_providers shipping_providers_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.shipping_providers
    ADD CONSTRAINT shipping_providers_pkey PRIMARY KEY (id);


--
-- Name: staff_notification_configs staff_notification_configs_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.staff_notification_configs
    ADD CONSTRAINT staff_notification_configs_pkey PRIMARY KEY (id);


--
-- Name: subscription_address_history subscription_address_history_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscription_address_history
    ADD CONSTRAINT subscription_address_history_pkey PRIMARY KEY (id);


--
-- Name: subscription_coupons subscription_coupons_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscription_coupons
    ADD CONSTRAINT subscription_coupons_pkey PRIMARY KEY (id);


--
-- Name: subscription_customizations subscription_customizations_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscription_customizations
    ADD CONSTRAINT subscription_customizations_pkey PRIMARY KEY (id);


--
-- Name: subscription_frequency_rules subscription_frequency_rules_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscription_frequency_rules
    ADD CONSTRAINT subscription_frequency_rules_pkey PRIMARY KEY (id);


--
-- Name: subscription_items subscription_items_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscription_items
    ADD CONSTRAINT subscription_items_pkey PRIMARY KEY (id);


--
-- Name: subscription_plan_products subscription_plan_products_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscription_plan_products
    ADD CONSTRAINT subscription_plan_products_pkey PRIMARY KEY (plan_id, product_id);


--
-- Name: subscription_plan_templates subscription_plan_templates_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscription_plan_templates
    ADD CONSTRAINT subscription_plan_templates_pkey PRIMARY KEY (id);


--
-- Name: subscription_plans subscription_plans_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscription_plans
    ADD CONSTRAINT subscription_plans_pkey PRIMARY KEY (id);


--
-- Name: subscription_shipping_configs subscription_shipping_configs_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscription_shipping_configs
    ADD CONSTRAINT subscription_shipping_configs_pkey PRIMARY KEY (id);


--
-- Name: subscriptions subscriptions_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscriptions
    ADD CONSTRAINT subscriptions_pkey PRIMARY KEY (id);


--
-- Name: system_config system_config_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.system_config
    ADD CONSTRAINT system_config_pkey PRIMARY KEY (config_key);


--
-- Name: subscription_shipping_configs uk_c2qg6w654hfkckljte5c7dmme; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscription_shipping_configs
    ADD CONSTRAINT uk_c2qg6w654hfkckljte5c7dmme UNIQUE (subscription_id);


--
-- Name: affiliate_coupons uk_affiliate_coupon_affiliate; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.affiliate_coupons
ADD CONSTRAINT uk_affiliate_coupon_affiliate UNIQUE (affiliate_id);


--
-- Name: affiliate_coupons uk_affiliate_coupon_code; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.affiliate_coupons
ADD CONSTRAINT uk_affiliate_coupon_code UNIQUE (code);


--
-- Name: affiliates uk_creator_user; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.affiliates
    ADD CONSTRAINT uk_creator_user UNIQUE (user_id);


--
-- Name: subscription_coupons uk_fnpdudyp5mcknhp4oaxvs3tgf; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscription_coupons
    ADD CONSTRAINT uk_fnpdudyp5mcknhp4oaxvs3tgf UNIQUE (code);


--
-- Name: staff_notification_configs uk_user_event; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.staff_notification_configs
    ADD CONSTRAINT uk_user_event UNIQUE (user_id, event_type);


--
-- Name: staff_notification_configs uksjjyxl9c8rc47f3wkeb34y4d6; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.staff_notification_configs
    ADD CONSTRAINT uksjjyxl9c8rc47f3wkeb34y4d6 UNIQUE (user_id, event_type);


--
-- Name: user_addresses user_addresses_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_addresses
    ADD CONSTRAINT user_addresses_pkey PRIMARY KEY (id);


--
-- Name: users users_email_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_email_key UNIQUE (email);


--
-- Name: users users_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_pkey PRIMARY KEY (id);


--
-- Name: service_providers ux_service_providers_type_code; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.service_providers
    ADD CONSTRAINT ux_service_providers_type_code UNIQUE (service_type, code);


--
-- Name: idx_analytics_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_analytics_created ON public.analytics_events USING btree (created_at);


--
-- Name: idx_analytics_events_variant_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_analytics_events_variant_id ON public.analytics_events USING btree (variant_id);


--
-- Name: idx_blog_categories_slug; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_blog_categories_slug ON public.blog_categories USING btree (slug);


--
-- Name: idx_blog_comments_post; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_blog_comments_post ON public.blog_comments USING btree (post_id);


--
-- Name: idx_blog_comments_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_blog_comments_status ON public.blog_comments USING btree (status);


--
-- Name: idx_blog_posts_category; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_blog_posts_category ON public.blog_posts USING btree (category_id);


--
-- Name: idx_blog_posts_slug; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_blog_posts_slug ON public.blog_posts USING btree (slug);


--
-- Name: idx_creator_commissions_creator_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_creator_commissions_creator_id ON public.affiliate_commissions USING btree (affiliate_id);


--
-- Name: idx_creator_commissions_order_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_creator_commissions_order_id ON public.affiliate_commissions USING btree (order_id);


--
-- Name: idx_creator_commissions_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_creator_commissions_status ON public.affiliate_commissions USING btree (status);


--
-- Name: idx_creator_coupons_creator_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_creator_coupons_creator_id ON public.affiliate_coupons USING btree (affiliate_id);


--
-- Name: idx_affiliate_coupon_usage_coupon_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_affiliate_coupon_usage_coupon_id ON public.affiliate_coupon_usages USING btree (affiliate_coupon_id);


--
-- Name: idx_affiliate_coupon_usage_user_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_affiliate_coupon_usage_user_id ON public.affiliate_coupon_usages USING btree (user_id);


--
-- Name: idx_creator_support_creator_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_creator_support_creator_id ON public.affiliate_support_messages USING btree (affiliate_id);


--
-- Name: idx_creator_support_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_creator_support_status ON public.affiliate_support_messages USING btree (status);


--
-- Name: idx_creators_code; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_creators_code ON public.affiliates USING btree (code);


--
-- Name: idx_creators_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_creators_status ON public.affiliates USING btree (status);


--
-- Name: idx_creators_user_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_creators_user_id ON public.affiliates USING btree (user_id);


--
-- Name: idx_email_queue_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_email_queue_status ON public.email_queue USING btree (status);


--
-- Name: idx_inventory_product; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_inventory_product ON public.inventory_movements USING btree (product_id);


--
-- Name: idx_order_items_order; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_order_items_order ON public.order_items USING btree (order_id);


--
-- Name: idx_orders_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_orders_created ON public.orders USING btree (created_at);


--
-- Name: idx_orders_order_number; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_orders_order_number ON public.orders USING btree (order_number);


--
-- Name: idx_orders_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_orders_status ON public.orders USING btree (status);


--
-- Name: idx_orders_user; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_orders_user ON public.orders USING btree (user_id);


--
-- NOTE: the partial unique indexes idx_product_media_cover (one is_cover=true
-- per variant) and idx_product_variant_main (one is_main=true per product) were
-- intentionally removed. They enforced a "single true row per group" business
-- rule that is checked per-statement, so swapping the flag within a single
-- transaction broke (Hibernate flushes the new true row's INSERT/UPDATE before
-- the old one's DELETE/UPDATE -> duplicate key 23505 -> 409). That invariant
-- belongs to the API (ProductVariantService.syncMedia.coverAssigned;
-- resetMainVariant + setIsMain), not the database. See docs/MEMORIA.md.
--


--
-- Name: idx_products_category; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_products_category ON public.products USING btree (category_id);


--
-- Name: idx_reviews_product; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_reviews_product ON public.reviews USING btree (product_id);


--
-- Name: idx_subscription_address_history_subscription_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_subscription_address_history_subscription_id ON public.subscription_address_history USING btree (subscription_id);


--
-- Name: idx_subscription_coupons_subscription_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_subscription_coupons_subscription_id ON public.subscription_coupons USING btree (subscription_id);


--
-- Name: idx_subscription_customizations_user_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_subscription_customizations_user_id ON public.subscription_customizations USING btree (user_id);


--
-- Name: idx_subscription_plan_templates_plan_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_subscription_plan_templates_plan_id ON public.subscription_plan_templates USING btree (plan_id);


--
-- Name: idx_users_email; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_users_email ON public.users USING btree (email);


--
-- Name: idx_variants_active; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_variants_active ON public.product_variants USING btree (active);


--
-- Name: idx_variants_product; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_variants_product ON public.product_variants USING btree (product_id);


--
-- Name: idx_variants_sku; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_variants_sku ON public.product_variants USING btree (sku);


-- Name: idx_webhook_processed_at; Type: INDEX; Schema: public; Owner: -

CREATE INDEX idx_webhook_processed_at ON public.webhook_processed_events USING btree (processed_at);


-- Name: abandoned_cart_configs abandoned_cart_configs_coupon_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.abandoned_cart_configs
    ADD CONSTRAINT abandoned_cart_configs_coupon_id_fkey FOREIGN KEY (coupon_id) REFERENCES public.coupons(id) ON DELETE SET NULL;


--
-- Name: analytics_events analytics_events_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.analytics_events
    ADD CONSTRAINT analytics_events_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id) ON DELETE SET NULL;


--
-- Name: analytics_events analytics_events_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.analytics_events
    ADD CONSTRAINT analytics_events_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE SET NULL;


--
-- Name: blog_categories blog_categories_parent_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.blog_categories
    ADD CONSTRAINT blog_categories_parent_id_fkey FOREIGN KEY (parent_id) REFERENCES public.blog_categories(id);


--
-- Name: blog_comments blog_comments_post_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.blog_comments
    ADD CONSTRAINT blog_comments_post_id_fkey FOREIGN KEY (post_id) REFERENCES public.blog_posts(id) ON DELETE CASCADE;


--
-- Name: blog_comments blog_comments_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.blog_comments
    ADD CONSTRAINT blog_comments_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: blog_post_products blog_post_products_post_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.blog_post_products
    ADD CONSTRAINT blog_post_products_post_id_fkey FOREIGN KEY (post_id) REFERENCES public.blog_posts(id) ON DELETE CASCADE;


--
-- Name: blog_posts blog_posts_category_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.blog_posts
    ADD CONSTRAINT blog_posts_category_id_fkey FOREIGN KEY (category_id) REFERENCES public.blog_categories(id);


--
-- Name: blog_posts blog_posts_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.blog_posts
    ADD CONSTRAINT blog_posts_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id) ON DELETE SET NULL;


--
-- Name: cart_items cart_items_cart_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.cart_items
    ADD CONSTRAINT cart_items_cart_id_fkey FOREIGN KEY (cart_id) REFERENCES public.carts(id) ON DELETE CASCADE;


--
-- Name: cart_items cart_items_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.cart_items
    ADD CONSTRAINT cart_items_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id) ON DELETE CASCADE;


--
-- Name: cart_items cart_items_variant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.cart_items
    ADD CONSTRAINT cart_items_variant_id_fkey FOREIGN KEY (variant_id) REFERENCES public.product_variants(id) ON DELETE CASCADE;


--
-- Name: carts carts_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.carts
    ADD CONSTRAINT carts_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: coupon_products coupon_products_coupon_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.coupon_products
    ADD CONSTRAINT coupon_products_coupon_id_fkey FOREIGN KEY (coupon_id) REFERENCES public.coupons(id) ON DELETE CASCADE;


--
-- Name: coupon_products coupon_products_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.coupon_products
    ADD CONSTRAINT coupon_products_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id) ON DELETE CASCADE;


--
-- Name: coupon_usages coupon_usages_coupon_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.coupon_usages
    ADD CONSTRAINT coupon_usages_coupon_id_fkey FOREIGN KEY (coupon_id) REFERENCES public.coupons(id) ON DELETE CASCADE;


--
-- Name: email_campaigns email_campaigns_signature_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.email_campaigns
    ADD CONSTRAINT email_campaigns_signature_id_fkey FOREIGN KEY (signature_id) REFERENCES public.email_signatures(id);


--
-- Name: email_templates email_templates_signature_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.email_templates
    ADD CONSTRAINT email_templates_signature_id_fkey FOREIGN KEY (signature_id) REFERENCES public.email_signatures(id);


--
-- Name: subscription_customizations fk10hdq7pc20ofkc9dg0kskpej4; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscription_customizations
    ADD CONSTRAINT fk10hdq7pc20ofkc9dg0kskpej4 FOREIGN KEY (plan_id) REFERENCES public.subscription_plans(id);


--
-- Name: subscription_customizations fk3ma5yko380jde7xm3qsrood9e; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscription_customizations
    ADD CONSTRAINT fk3ma5yko380jde7xm3qsrood9e FOREIGN KEY (template_id) REFERENCES public.subscription_plan_templates(id);


--
-- Name: affiliate_commissions fk_commission_creator; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.affiliate_commissions
    ADD CONSTRAINT fk_commission_creator FOREIGN KEY (affiliate_id) REFERENCES public.affiliates(id) ON DELETE CASCADE;


--
-- Name: affiliate_commissions fk_commission_order; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.affiliate_commissions
    ADD CONSTRAINT fk_commission_order FOREIGN KEY (order_id) REFERENCES public.orders(id) ON DELETE CASCADE;


--
-- Name: affiliate_coupon_usages fk_affiliate_coupon_usage_coupon; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.affiliate_coupon_usages
ADD CONSTRAINT fk_affiliate_coupon_usage_coupon FOREIGN KEY (affiliate_coupon_id) REFERENCES public.affiliate_coupons(id) ON DELETE CASCADE;


--
-- Name: affiliate_coupons fk_creator_coupon_creator; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.affiliate_coupons
    ADD CONSTRAINT fk_creator_coupon_creator FOREIGN KEY (affiliate_id) REFERENCES public.affiliates(id) ON DELETE CASCADE;


--
-- Name: affiliates fk_creator_user; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.affiliates
    ADD CONSTRAINT fk_creator_user FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: staff_notification_configs fk_staff_notif_user; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.staff_notification_configs
    ADD CONSTRAINT fk_staff_notif_user FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: affiliate_support_messages fk_support_creator; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.affiliate_support_messages
    ADD CONSTRAINT fk_support_creator FOREIGN KEY (affiliate_id) REFERENCES public.affiliates(id) ON DELETE CASCADE;


--
-- Name: subscription_coupons fka08buwgrepix1lbkpiu5x6h4o; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscription_coupons
    ADD CONSTRAINT fka08buwgrepix1lbkpiu5x6h4o FOREIGN KEY (subscription_id) REFERENCES public.subscriptions(id);


--
-- Name: subscription_shipping_configs fkf53u6p29kklpnm6s3xejo52kx; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscription_shipping_configs
    ADD CONSTRAINT fkf53u6p29kklpnm6s3xejo52kx FOREIGN KEY (subscription_id) REFERENCES public.subscriptions(id);


--
-- Name: subscription_customizations fkp61xtqk831ui4b0dplu7ua1ec; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscription_customizations
    ADD CONSTRAINT fkp61xtqk831ui4b0dplu7ua1ec FOREIGN KEY (user_id) REFERENCES public.users(id);


--
-- Name: analytics_events fkppt78grm2gvk31nc9xmb3lwqv; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.analytics_events
    ADD CONSTRAINT fkppt78grm2gvk31nc9xmb3lwqv FOREIGN KEY (variant_id) REFERENCES public.product_variants(id);


--
-- Name: subscription_plan_templates fkrhggkuuwmo2jxagbehirtk0g0; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscription_plan_templates
    ADD CONSTRAINT fkrhggkuuwmo2jxagbehirtk0g0 FOREIGN KEY (plan_id) REFERENCES public.subscription_plans(id);


--
-- Name: inventory_movements inventory_movements_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.inventory_movements
    ADD CONSTRAINT inventory_movements_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id) ON DELETE CASCADE;


--
-- Name: order_items order_items_order_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.order_items
    ADD CONSTRAINT order_items_order_id_fkey FOREIGN KEY (order_id) REFERENCES public.orders(id) ON DELETE CASCADE;


--
-- Name: order_items order_items_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.order_items
    ADD CONSTRAINT order_items_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id) ON DELETE SET NULL;


--
-- Name: order_items order_items_variant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.order_items
    ADD CONSTRAINT order_items_variant_id_fkey FOREIGN KEY (variant_id) REFERENCES public.product_variants(id) ON DELETE SET NULL;


--
-- Name: orders orders_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT orders_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE SET NULL;


--
-- Name: product_favorites product_favorites_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_favorites
    ADD CONSTRAINT product_favorites_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id) ON DELETE CASCADE;


--
-- Name: product_favorites product_favorites_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_favorites
    ADD CONSTRAINT product_favorites_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: product_media product_media_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_media
    ADD CONSTRAINT product_media_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id) ON DELETE CASCADE;


--
-- Name: product_media product_media_variant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_media
    ADD CONSTRAINT product_media_variant_id_fkey FOREIGN KEY (variant_id) REFERENCES public.product_variants(id) ON DELETE SET NULL;


--
-- Name: product_questions product_questions_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_questions
    ADD CONSTRAINT product_questions_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id) ON DELETE CASCADE;


--
-- Name: product_questions product_questions_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_questions
    ADD CONSTRAINT product_questions_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id);


--
-- Name: product_subscriptions product_subscriptions_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_subscriptions
    ADD CONSTRAINT product_subscriptions_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id) ON DELETE CASCADE;


--
-- Name: product_subscriptions product_subscriptions_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_subscriptions
    ADD CONSTRAINT product_subscriptions_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id);


--
-- Name: product_variants product_variants_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_variants
    ADD CONSTRAINT product_variants_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id) ON DELETE CASCADE;


--
-- Name: product_view_history product_view_history_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_view_history
    ADD CONSTRAINT product_view_history_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id) ON DELETE CASCADE;


--
-- Name: product_view_history product_view_history_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_view_history
    ADD CONSTRAINT product_view_history_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: products products_category_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.products
    ADD CONSTRAINT products_category_id_fkey FOREIGN KEY (category_id) REFERENCES public.categories(id) ON DELETE SET NULL;


--
-- Name: review_media review_media_review_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.review_media
    ADD CONSTRAINT review_media_review_id_fkey FOREIGN KEY (review_id) REFERENCES public.reviews(id) ON DELETE CASCADE;


--
-- Name: reviews reviews_order_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reviews
    ADD CONSTRAINT reviews_order_id_fkey FOREIGN KEY (order_id) REFERENCES public.orders(id) ON DELETE SET NULL;


--
-- Name: reviews reviews_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reviews
    ADD CONSTRAINT reviews_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id) ON DELETE CASCADE;


--
-- Name: reviews reviews_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reviews
    ADD CONSTRAINT reviews_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE SET NULL;


--
-- Name: service_provider_configs service_provider_configs_provider_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.service_provider_configs
    ADD CONSTRAINT service_provider_configs_provider_id_fkey FOREIGN KEY (provider_id) REFERENCES public.service_providers(id) ON DELETE CASCADE;


--
-- Name: subscription_frequency_rules subscription_frequency_rules_plan_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscription_frequency_rules
    ADD CONSTRAINT subscription_frequency_rules_plan_id_fkey FOREIGN KEY (plan_id) REFERENCES public.subscription_plans(id) ON DELETE CASCADE;


--
-- Name: subscription_items subscription_items_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscription_items
    ADD CONSTRAINT subscription_items_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id) ON DELETE CASCADE;


--
-- Name: subscription_items subscription_items_subscription_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscription_items
    ADD CONSTRAINT subscription_items_subscription_id_fkey FOREIGN KEY (subscription_id) REFERENCES public.subscriptions(id) ON DELETE CASCADE;


--
-- Name: subscription_items subscription_items_variant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscription_items
    ADD CONSTRAINT subscription_items_variant_id_fkey FOREIGN KEY (variant_id) REFERENCES public.product_variants(id) ON DELETE SET NULL;


--
-- Name: subscription_plan_products subscription_plan_products_plan_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscription_plan_products
    ADD CONSTRAINT subscription_plan_products_plan_id_fkey FOREIGN KEY (plan_id) REFERENCES public.subscription_plans(id) ON DELETE CASCADE;


--
-- Name: subscription_plan_products subscription_plan_products_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscription_plan_products
    ADD CONSTRAINT subscription_plan_products_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id) ON DELETE CASCADE;


--
-- Name: subscriptions subscriptions_plan_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscriptions
    ADD CONSTRAINT subscriptions_plan_id_fkey FOREIGN KEY (plan_id) REFERENCES public.subscription_plans(id);


--
-- Name: subscriptions subscriptions_shipping_address_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscriptions
    ADD CONSTRAINT subscriptions_shipping_address_id_fkey FOREIGN KEY (shipping_address_id) REFERENCES public.user_addresses(id);


--
-- Name: subscriptions subscriptions_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.subscriptions
    ADD CONSTRAINT subscriptions_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id);


--
-- Name: user_addresses user_addresses_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_addresses
    ADD CONSTRAINT user_addresses_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- PostgreSQL database dump complete
--

--
-- Name: saved_cards; Type: TABLE; Schema: public; Owner: -
-- Rastreia cartões adicionados exclusivamente via o sistema Ateliê,
-- filtrando cartões herdados de outras integrações do Mercado Pago.
--

CREATE TABLE public.saved_cards (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    user_id uuid NOT NULL,
    gateway_card_id character varying(100) NOT NULL,
    last_four_digits character varying(4),
    payment_method_id character varying(50),
    issuer_name character varying(255),
    expiration_month integer,
    expiration_year integer,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL
);

ALTER TABLE ONLY public.saved_cards
    ADD CONSTRAINT saved_cards_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.saved_cards
    ADD CONSTRAINT saved_cards_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;

CREATE UNIQUE INDEX idx_saved_cards_user_gateway ON public.saved_cards (user_id, gateway_card_id);

CREATE INDEX idx_saved_cards_user ON public.saved_cards (user_id);

--
-- Garante que config_json do MERCADO_PAGO nunca contenha "mode".
-- mode/credenciais MP são lidos exclusivamente do .env (app.mercadopago.mode).
-- Em DB recém-criado este UPDATE é no-op (a tabela é vazia).
--

UPDATE public.service_provider_configs
SET config_json = (config_json::jsonb - 'mode')::json
WHERE provider_id IN (
    SELECT id FROM public.service_providers WHERE code = 'MERCADO_PAGO'
);


--
-- Refresh tokens with rotation + reuse detection (per RFC 6749 / OAuth 2.1).
-- (Consolidated into the V1 baseline — was previously V2__refresh_tokens.sql.)
--
-- Strategy:
-- * Opaque random token (256 bits) is hashed (SHA-256) before persistence.
--   The raw value is delivered to the client in an HttpOnly cookie and is
--   never stored on the server.
-- * Each rotation marks the old row as revoked and links replaced_by_id to
--   the new row. All tokens in a single login session share family_id so
--   a detected reuse can revoke the entire chain at once.
-- * app_id distinguishes store/dashboard sessions and keeps cookies scoped.
--

CREATE TABLE public.refresh_tokens (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    user_id uuid NOT NULL,
    token_hash varchar(64) NOT NULL,
    family_id uuid NOT NULL,
    app_id varchar(20) NOT NULL,
    expires_at timestamp without time zone NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    revoked_at timestamp without time zone,
    replaced_by_id uuid,
    user_agent varchar(500),
    ip_address varchar(45)
);

ALTER TABLE ONLY public.refresh_tokens
    ADD CONSTRAINT refresh_tokens_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.refresh_tokens
    ADD CONSTRAINT refresh_tokens_token_hash_key UNIQUE (token_hash);

ALTER TABLE ONLY public.refresh_tokens
    ADD CONSTRAINT refresh_tokens_user_id_fkey FOREIGN KEY (user_id)
        REFERENCES public.users(id) ON DELETE CASCADE;

ALTER TABLE ONLY public.refresh_tokens
    ADD CONSTRAINT refresh_tokens_replaced_by_id_fkey FOREIGN KEY (replaced_by_id)
        REFERENCES public.refresh_tokens(id) ON DELETE SET NULL;

CREATE INDEX idx_refresh_tokens_user_id ON public.refresh_tokens USING btree (user_id);
CREATE INDEX idx_refresh_tokens_family_id ON public.refresh_tokens USING btree (family_id);
CREATE INDEX idx_refresh_tokens_expires_at ON public.refresh_tokens USING btree (expires_at);


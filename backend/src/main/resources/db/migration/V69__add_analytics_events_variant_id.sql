-- V69__add_analytics_events_variant_id.sql
-- AnalyticsEventEntity tem @ManyToOne ProductVariantEntity com
-- @JoinColumn(name = "variant_id"), mas a coluna nunca foi criada via
-- migration (ddl-auto=update a criou em dev silenciosamente).
--
-- ON DELETE SET NULL para preservar histórico de analytics se a variante
-- for excluída.

ALTER TABLE analytics_events
    ADD COLUMN IF NOT EXISTS variant_id UUID REFERENCES product_variants(id) ON DELETE SET NULL;

CREATE INDEX IF NOT EXISTS idx_analytics_events_variant_id ON analytics_events(variant_id);

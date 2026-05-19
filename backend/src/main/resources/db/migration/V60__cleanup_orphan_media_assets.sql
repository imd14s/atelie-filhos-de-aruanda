-- Limpa mídias órfãs do catálogo `media_assets`.
--
-- Contexto: `media_assets` é uma tabela catálogo sem FK para `product_media`,
-- `review_media` ou `blog_posts`. Quando mídias são removidas de produtos/avaliações,
-- as linhas em `product_media`/`review_media` eram deletadas (cascade do banco),
-- mas as entradas correspondentes em `media_assets` e os arquivos físicos no
-- disco permaneciam — acumulando lixo (especialmente vídeos .mp4).
--
-- Esta migração:
-- 1. Remove de `media_assets` as linhas cujo `storage_key` não é referenciado
--    em nenhuma tabela de mídia (product_media, review_media, blog_posts).
-- 2. É idempotente e segura — só deleta órfãos, nunca mídias em uso.

DELETE FROM media_assets
WHERE storage_key NOT IN (
    SELECT url FROM product_media
    UNION
    SELECT url FROM review_media
    UNION
    SELECT cover_image_url FROM blog_posts WHERE cover_image_url IS NOT NULL
)
AND storage_key IS NOT NULL;

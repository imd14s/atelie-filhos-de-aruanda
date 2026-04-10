-- Add slug column to blog_posts table (idempotent)
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns 
        WHERE table_name = 'blog_posts' AND column_name = 'slug'
    ) THEN
        ALTER TABLE blog_posts ADD COLUMN slug VARCHAR(200) UNIQUE;
    END IF;
END $$;

-- Create index for slug lookup (idempotent)
CREATE INDEX IF NOT EXISTS idx_blog_posts_slug ON blog_posts(slug);
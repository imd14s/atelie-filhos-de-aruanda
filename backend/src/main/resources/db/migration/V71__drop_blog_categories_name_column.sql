-- Migration: V71__drop_blog_categories_name_column.sql
-- Description: Remove redundant 'name' column from blog_categories if it exists.

ALTER TABLE blog_categories DROP COLUMN IF EXISTS name;

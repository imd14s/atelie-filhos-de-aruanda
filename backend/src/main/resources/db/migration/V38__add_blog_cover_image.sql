-- Migration: V38__add_blog_cover_image.sql
-- Description: Adds cover_image_url column to blog_posts table for storing uploaded cover images.

ALTER TABLE blog_posts ADD COLUMN cover_image_url VARCHAR(500);

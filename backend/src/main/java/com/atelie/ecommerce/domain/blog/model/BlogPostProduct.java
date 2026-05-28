package com.atelie.ecommerce.domain.blog.model;

import java.util.UUID;

/** Entidade para vinculação entre Posts do Blog e Produtos da Loja. */
public class BlogPostProduct {
    private UUID id;
    private UUID postId;
    private UUID productId;
    private Integer position;

    public BlogPostProduct() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getPostId() { return postId; }
    public void setPostId(UUID postId) { this.postId = postId; }
    public UUID getProductId() { return productId; }
    public void setProductId(UUID productId) { this.productId = productId; }
    public Integer getPosition() { return position; }
    public void setPosition(Integer position) { this.position = position; }

    public static BlogPostProductBuilder builder() { return new BlogPostProductBuilder(); }

    public static class BlogPostProductBuilder {
        private UUID id;
        private UUID postId;
        private UUID productId;
        private Integer position;

        public BlogPostProductBuilder id(UUID id) { this.id = id; return this; }
        public BlogPostProductBuilder postId(UUID postId) { this.postId = postId; return this; }
        public BlogPostProductBuilder productId(UUID productId) { this.productId = productId; return this; }
        public BlogPostProductBuilder position(Integer position) { this.position = position; return this; }

        public BlogPostProduct build() {
            BlogPostProduct blogPostProduct = new BlogPostProduct();
            blogPostProduct.setId(id);
            blogPostProduct.setPostId(postId);
            blogPostProduct.setProductId(productId);
            blogPostProduct.setPosition(position);
            return blogPostProduct;
        }
    }
}

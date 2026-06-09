package com.atelie.ecommerce.application.dto.blog;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * DTO para vinculação entre Posts do Blog e Produtos da Loja. Contém
 * informações básicas do produto para exibição em carrossel no frontend.
 */
public class BlogPostProductDto {
    private UUID productId;
    private UUID parentProductId;
    private Integer position;
    private String title;
    private String slug;
    private BigDecimal price;
    private String imageUrl;

    public BlogPostProductDto() {}

    public UUID getProductId() { return productId; }
    public void setProductId(UUID productId) { this.productId = productId; }
    public UUID getParentProductId() { return parentProductId; }
    public void setParentProductId(UUID parentProductId) { this.parentProductId = parentProductId; }
    public Integer getPosition() { return position; }
    public void setPosition(Integer position) { this.position = position; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public static BlogPostProductDtoBuilder builder() { return new BlogPostProductDtoBuilder(); }

    public static class BlogPostProductDtoBuilder {
        private UUID productId;
        private UUID parentProductId;
        private Integer position;
        private String title;
        private String slug;
        private BigDecimal price;
        private String imageUrl;

        public BlogPostProductDtoBuilder productId(UUID productId) { this.productId = productId; return this; }
        public BlogPostProductDtoBuilder parentProductId(UUID parentProductId) { this.parentProductId = parentProductId; return this; }
        public BlogPostProductDtoBuilder position(Integer position) { this.position = position; return this; }
        public BlogPostProductDtoBuilder title(String title) { this.title = title; return this; }
        public BlogPostProductDtoBuilder slug(String slug) { this.slug = slug; return this; }
        public BlogPostProductDtoBuilder price(BigDecimal price) { this.price = price; return this; }
        public BlogPostProductDtoBuilder imageUrl(String imageUrl) { this.imageUrl = imageUrl; return this; }

        public BlogPostProductDto build() {
            BlogPostProductDto productDto = new BlogPostProductDto();
            productDto.setProductId(productId);
            productDto.setParentProductId(parentProductId);
            productDto.setPosition(position);
            productDto.setTitle(title);
            productDto.setSlug(slug);
            productDto.setPrice(price);
            productDto.setImageUrl(imageUrl);
            return productDto;
        }
    }
}

package com.atelie.ecommerce.infrastructure.persistence.blog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "blog_post_products")
@Getter
@Setter
public class BlogPostProductEntity {

    @Id
    private UUID id;

    @Column(name = "post_id", nullable = false)
    private UUID postId;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    private Integer position;

    public BlogPostProductEntity() {
        if (this.id == null) this.id = UUID.randomUUID();
    }
}

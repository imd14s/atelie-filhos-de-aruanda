package com.atelie.ecommerce.infrastructure.persistence.blog;

import java.util.UUID;

import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "blog_post_products")
@Getter
@Setter
public class BlogPostProductEntity {

@Id
    @Column(name = "id")
    private UUID linkId;

	@Column(name = "post_id", nullable = false)
	private UUID postId;

	@Column(name = "product_id", nullable = false)
	private UUID productId;

	private Integer position;

public BlogPostProductEntity() {
        if (this.linkId == null)
            this.linkId = UUID.randomUUID();
    }

 public void setId(UUID id) {
     this.linkId = id;
 }
}

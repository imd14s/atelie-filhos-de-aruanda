package com.atelie.ecommerce.infrastructure.persistence.blog;


import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
@Repository
public interface SpringBlogPostProductRepository extends JpaRepository<BlogPostProductEntity, UUID> {
    List<BlogPostProductEntity> findByPostIdOrderByPositionAsc(UUID postId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    void deleteByPostId(UUID postId);
}

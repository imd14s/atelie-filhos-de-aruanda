package com.atelie.ecommerce.infrastructure.persistence.blog;

import com.atelie.ecommerce.domain.blog.model.BlogCategory;
import com.atelie.ecommerce.domain.blog.model.BlogComment;
import com.atelie.ecommerce.domain.blog.model.BlogPost;
import com.atelie.ecommerce.domain.blog.model.BlogPostProduct;
import com.atelie.ecommerce.domain.blog.repository.BlogRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class JpaBlogRepository implements BlogRepository {

    private final SpringBlogPostRepository postRepository;
    private final SpringBlogCategoryRepository categoryRepository;
    private final SpringBlogPostProductRepository postProductRepository;
    private final SpringBlogCommentRepository commentRepository;

    @PersistenceContext
    private EntityManager entityManager;

    // --- BlogPost Mappers ---
    private BlogPost mapToDomain(BlogPostEntity entity) {
        return BlogPost.builder()
                .id(entity.getId())
                .title(entity.getTitle())
                .slug(entity.getSlug())
                .content(entity.getContent())
                .coverImageUrl(entity.getCoverImageUrl())
                .videoUrl(entity.getVideoUrl())
                .categoryId(entity.getCategoryId())
                .productId(entity.getProductId())
                .active(entity.getActive())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private BlogPostEntity mapToEntity(BlogPost domain) {
        BlogPostEntity entity = new BlogPostEntity();
        if (domain.getId() != null) entity.setId(domain.getId());
        entity.setTitle(domain.getTitle());
        entity.setSlug(domain.getSlug());
        entity.setContent(domain.getContent());
        entity.setCoverImageUrl(domain.getCoverImageUrl());
        entity.setVideoUrl(domain.getVideoUrl());
        entity.setCategoryId(domain.getCategoryId());
        entity.setProductId(domain.getProductId());
        entity.setActive(domain.getActive());
        entity.setCreatedAt(domain.getCreatedAt());
        entity.setUpdatedAt(domain.getUpdatedAt());
        return entity;
    }

    // --- BlogCategory Mappers ---
    private BlogCategory mapToDomain(BlogCategoryEntity entity) {
        return BlogCategory.builder()
                .id(entity.getId())
                .name(entity.getName())
                .slug(entity.getSlug())
                .parentId(entity.getParentId())
                .active(entity.getActive())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private BlogCategoryEntity mapToEntity(BlogCategory domain) {
        BlogCategoryEntity entity = new BlogCategoryEntity();
        entity.setId(domain.getId());
        entity.setName(domain.getName());
        entity.setSlug(domain.getSlug());
        entity.setParentId(domain.getParentId());
        entity.setActive(domain.getActive());
        entity.setCreatedAt(domain.getCreatedAt());
        entity.setUpdatedAt(domain.getUpdatedAt());
        return entity;
    }

    // --- BlogPostProduct Mappers ---
    private BlogPostProduct mapToDomain(BlogPostProductEntity entity) {
        return BlogPostProduct.builder()
                .id(entity.getId())
                .postId(entity.getPostId())
                .productId(entity.getProductId())
                .position(entity.getPosition())
                .build();
    }

    private BlogPostProductEntity mapToEntity(BlogPostProduct domain) {
        BlogPostProductEntity entity = new BlogPostProductEntity();
        if (domain.getId() != null) entity.setId(domain.getId());
        entity.setPostId(domain.getPostId());
        entity.setProductId(domain.getProductId());
        entity.setPosition(domain.getPosition());
        return entity;
    }

    // --- BlogComment Mappers ---
    private BlogComment mapToDomain(BlogCommentEntity entity) {
        return BlogComment.builder()
                .id(entity.getId())
                .postId(entity.getPostId())
                .userId(entity.getUserId())
                .content(entity.getContent())
                .status(entity.getStatus())
                .createdAt(entity.getCreatedAt())
                .build();
    }

    private BlogCommentEntity mapToEntity(BlogComment domain) {
        BlogCommentEntity entity = new BlogCommentEntity();
        entity.setId(domain.getId());
        entity.setPostId(domain.getPostId());
        entity.setUserId(domain.getUserId());
        entity.setContent(domain.getContent());
        entity.setStatus(domain.getStatus());
        entity.setCreatedAt(domain.getCreatedAt());
        return entity;
    }

    // --- BlogRepository Implementation ---

    @Override
    @Transactional
    public BlogPost savePost(BlogPost post) {
        BlogPostEntity entity;
        if (post.getId() != null) {
            entity = entityManager.find(BlogPostEntity.class, post.getId());
            if (entity == null) {
                entity = new BlogPostEntity();
                entity.setId(post.getId());
            }
        } else {
            entity = new BlogPostEntity();
        }

        entity.setTitle(post.getTitle());
        entity.setSlug(post.getSlug());
        entity.setContent(post.getContent());
        entity.setCoverImageUrl(post.getCoverImageUrl());
        entity.setVideoUrl(post.getVideoUrl());
        entity.setCategoryId(post.getCategoryId());
        entity.setProductId(post.getProductId());
        entity.setActive(post.getActive());
        
        if (entity.getId() == null) {
            entityManager.persist(entity);
        } else {
            entity = entityManager.merge(entity);
        }

        return mapToDomain(entity);
    }

    @Override
    public Optional<BlogPost> findPostById(UUID id) {
        return postRepository.findById(id).map(this::mapToDomain);
    }

    @Override
    public Optional<BlogPost> findPostBySlug(String slug) {
        return postRepository.findBySlug(slug).map(this::mapToDomain);
    }

    @Override
    public List<BlogPost> findAllPosts(boolean activeOnly) {
        List<BlogPostEntity> entities = activeOnly ? 
            postRepository.findByActive(true) : 
            postRepository.findAll();
        return entities.stream().map(this::mapToDomain).collect(Collectors.toList());
    }

    @Override
    public List<BlogPost> findPostsByCategory(UUID categoryId, boolean activeOnly) {
        List<BlogPostEntity> entities = activeOnly ? 
            postRepository.findByCategoryIdAndActive(categoryId, true) : 
            postRepository.findByCategoryId(categoryId);
        return entities.stream().map(this::mapToDomain).collect(Collectors.toList());
    }

    @Override
    public List<BlogPost> findPostsByCategorySlug(String slug, boolean activeOnly) {
        return postRepository.findByCategorySlug(slug, activeOnly).stream()
                .map(this::mapToDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void deletePost(UUID id) {
        postRepository.deleteById(id);
    }

    @Override
    @Transactional
    public BlogCategory saveCategory(BlogCategory category) {
        BlogCategoryEntity entity;
        if (category.getId() != null) {
            entity = entityManager.find(BlogCategoryEntity.class, category.getId());
            if (entity == null) {
                entity = new BlogCategoryEntity();
                entity.setId(category.getId());
            }
        } else {
            entity = new BlogCategoryEntity();
        }

        entity.setName(category.getName());
        entity.setSlug(category.getSlug());
        entity.setParentId(category.getParentId());
        entity.setActive(category.getActive());

        if (entity.getId() == null) {
            entityManager.persist(entity);
        } else {
            entity = entityManager.merge(entity);
        }

        return mapToDomain(entity);
    }

    @Override
    public boolean existsPostBySlug(String slug) {
        return postRepository.existsBySlug(slug);
    }

    @Override
    public boolean existsPostBySlugAndIdNot(String slug, UUID id) {
        return postRepository.existsBySlugAndIdNot(slug, id);
    }

    @Override
    public boolean existsCategoryBySlug(String slug) {
        return categoryRepository.existsBySlug(slug);
    }

    @Override
    public boolean existsCategoryBySlugAndIdNot(String slug, UUID id) {
        return categoryRepository.existsBySlugAndIdNot(slug, id);
    }

    @Override
    public Optional<BlogCategory> findCategoryById(UUID id) {
        return categoryRepository.findById(id).map(this::mapToDomain);
    }

    @Override
    public Optional<BlogCategory> findCategoryBySlug(String slug) {
        return categoryRepository.findBySlug(slug).map(this::mapToDomain);
    }

    @Override
    public List<BlogCategory> findAllCategories(boolean activeOnly) {
        List<BlogCategoryEntity> entities = activeOnly ? 
            categoryRepository.findByActive(true) : 
            categoryRepository.findAll();
        return entities.stream().map(this::mapToDomain).collect(Collectors.toList());
    }

    @Override
    public List<BlogCategory> findCategoriesByParent(UUID parentId, boolean activeOnly) {
        List<BlogCategoryEntity> entities = activeOnly ? 
            categoryRepository.findByParentIdAndActive(parentId, true) : 
            categoryRepository.findByParentId(parentId);
        return entities.stream().map(this::mapToDomain).collect(Collectors.toList());
    }

    @Override
    public void deleteCategory(UUID id) {
        categoryRepository.deleteById(id);
    }

    @Override
    @Transactional
    public void savePostProducts(UUID postId, List<BlogPostProduct> products) {
        postProductRepository.deleteByPostId(postId);
        entityManager.flush(); // Garante que o DELETE seja processado antes do SAVE (Fix 409)
        
        List<BlogPostProductEntity> entities = products.stream()
                .map(this::mapToEntity)
                .collect(Collectors.toList());
        postProductRepository.saveAll(entities);
    }

    @Override
    public List<BlogPostProduct> findProductsByPost(UUID postId) {
        return postProductRepository.findByPostIdOrderByPositionAsc(postId).stream()
                .map(this::mapToDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void removeProductsFromPost(UUID postId) {
        postProductRepository.deleteByPostId(postId);
    }

    @Override
    public BlogComment saveComment(BlogComment comment) {
        return mapToDomain(commentRepository.save(mapToEntity(comment)));
    }

    @Override
    public Optional<BlogComment> findCommentById(UUID id) {
        return commentRepository.findById(id).map(this::mapToDomain);
    }

    @Override
    public List<BlogComment> findCommentsByPost(UUID postId, String status) {
        if (status != null) {
            return commentRepository.findByPostIdAndStatusOrderByCreatedAtDesc(postId, status).stream()
                    .map(this::mapToDomain)
                    .collect(Collectors.toList());
        }
        return commentRepository.findByPostId(postId).stream()
                .map(this::mapToDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<BlogComment> findAllComments(String status) {
        if (status != null) {
            return commentRepository.findByStatusOrderByCreatedAtDesc(status).stream()
                    .map(this::mapToDomain)
                    .collect(Collectors.toList());
        }
        return commentRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::mapToDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void deleteComment(UUID id) {
        commentRepository.deleteById(id);
    }
}

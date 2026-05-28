package com.atelie.ecommerce.infrastructure.persistence.blog;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.blog.model.BlogCategory;
import com.atelie.ecommerce.domain.blog.model.BlogComment;
import com.atelie.ecommerce.domain.blog.model.BlogPost;
import com.atelie.ecommerce.domain.blog.model.BlogPostProduct;
import com.atelie.ecommerce.domain.blog.repository.BlogRepository;
import com.atelie.ecommerce.infrastructure.persistence.blog.mapper.BlogPersistenceMapper;

@Repository
@RequiredArgsConstructor
public class JpaBlogRepository implements BlogRepository {

	private final SpringBlogPostRepository postRepository;
	private final SpringBlogCategoryRepository categoryRepository;
	private final SpringBlogPostProductRepository postProductRepository;
	private final SpringBlogCommentRepository commentRepository;
	private final BlogPersistenceMapper blogMapper;

	@PersistenceContext
	private EntityManager entityManager;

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

		entity.setTitle(post.getName());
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

		return blogMapper.toDomain(entity);
	}

	@Override
	public Optional<BlogPost> findPostById(UUID recordId) {
		return postRepository.findById(recordId).map(blogMapper::toDomain);
	}

	@Override
	public Optional<BlogPost> findPostBySlug(String slug) {
		return postRepository.findBySlug(slug).map(blogMapper::toDomain);
	}

	@Override
	public Page<BlogPost> findAllPosts(boolean activeOnly, Pageable pageable) {
		Page<BlogPostEntity> entities = activeOnly ? postRepository.findByActive(true, pageable)
				: postRepository.findAll(pageable);
		return entities.map(blogMapper::toDomain);
	}

	@Override
	public Page<BlogPost> findPostsByCategory(UUID categoryId, boolean activeOnly, Pageable pageable) {
		Page<BlogPostEntity> entities = activeOnly ? postRepository.findByCategoryIdAndActive(categoryId, true, pageable)
				: postRepository.findByCategoryId(categoryId, pageable);
		return entities.map(blogMapper::toDomain);
	}

	@Override
	public List<BlogPost> findPostsByCategoryList(UUID categoryId, boolean activeOnly) {
		List<BlogPostEntity> entities = activeOnly ? postRepository.findByCategoryIdAndActive(categoryId, true)
				: postRepository.findByCategoryId(categoryId);
		return blogMapper.toDomainPostList(entities);
	}

	@Override
	public void deletePost(UUID recordId) {
		postRepository.deleteById(recordId);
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

		entity.setTitle(category.getTitle());
        entity.setSlug(category.getSlug());
		entity.setParentId(category.getParentId());
		entity.setActive(category.getActive());

		if (entity.getId() == null) {
			entityManager.persist(entity);
		} else {
			entity = entityManager.merge(entity);
		}

		return blogMapper.toDomain(entity);
	}

	@Override
	public Optional<BlogCategory> findCategoryById(UUID recordId) {
		return categoryRepository.findById(recordId).map(blogMapper::toDomain);
	}

	@Override
	public Optional<BlogCategory> findCategoryBySlug(String slug) {
		return categoryRepository.findBySlug(slug).map(blogMapper::toDomain);
	}

	@Override
	public Page<BlogCategory> findAllCategories(boolean activeOnly, Pageable pageable) {
		Page<BlogCategoryEntity> entities = activeOnly ? categoryRepository.findByActive(true, pageable)
				: categoryRepository.findAll(pageable);
		return entities.map(blogMapper::toDomain);
	}

	@Override
	public List<BlogCategory> findAllCategories(boolean activeOnly) {
		List<BlogCategoryEntity> entities = activeOnly ? categoryRepository.findByActive(true)
				: categoryRepository.findAll();
		return blogMapper.toDomainCategoryList(entities);
	}

	@Override
	public List<BlogCategory> findCategoriesByParent(UUID parentId, boolean activeOnly) {
		List<BlogCategoryEntity> entities = activeOnly ? categoryRepository.findByParentIdAndActive(parentId, true)
				: categoryRepository.findByParentId(parentId);
		return blogMapper.toDomainCategoryList(entities);
	}

	@Override
	public void deleteCategory(UUID recordId) {
		categoryRepository.deleteById(recordId);
	}

@Override
@Transactional
public void savePostProducts(UUID postId, List<BlogPostProduct> products) {
postProductRepository.deleteByPostId(postId);
entityManager.flush(); // Garante que o DELETE seja processado antes do SAVE (Fix 409)

List<BlogPostProductEntity> entities = products.stream().map(blogMapper::toEntity).collect(Collectors.toList());
entities.forEach(entity -> {
if (entity.getLinkId() == null) {
entity.setLinkId(UUID.randomUUID());
}
});
postProductRepository.saveAll(entities);
}

	@Override
	public List<BlogPostProduct> findProductsByPost(UUID postId) {
		return blogMapper.toDomainProductList(postProductRepository.findByPostIdOrderByPositionAsc(postId));
	}

	@Override
	public void removeProductsFromPost(UUID postId) {
		postProductRepository.deleteByPostId(postId);
	}

	@Override
	public BlogComment saveComment(BlogComment comment) {
		return blogMapper.toDomain(commentRepository.save(blogMapper.toEntity(comment)));
	}

	@Override
	public Optional<BlogComment> findCommentById(UUID recordId) {
		return commentRepository.findById(recordId).map(blogMapper::toDomain);
	}

	@Override
	public Page<BlogComment> findCommentsByPost(UUID postId, String status, Pageable pageable) {
		Page<BlogCommentEntity> entities;
		if (status != null) {
			entities = commentRepository.findByPostIdAndStatusOrderByCreatedAtDesc(postId, status, pageable);
		} else {
			entities = commentRepository.findByPostId(postId, pageable);
		}
		return entities.map(blogMapper::toDomain);
	}

	@Override
	public Page<BlogComment> findAllComments(String status, Pageable pageable) {
		Page<BlogCommentEntity> entities;
		if (status != null) {
			entities = commentRepository.findByStatusOrderByCreatedAtDesc(status, pageable);
		} else {
			entities = commentRepository.findAllByOrderByCreatedAtDesc(pageable);
		}
		return entities.map(blogMapper::toDomain);
	}

	@Override
	public void deleteComment(UUID recordId) {
		commentRepository.deleteById(recordId);
	}
}

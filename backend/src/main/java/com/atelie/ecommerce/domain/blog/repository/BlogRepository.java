package com.atelie.ecommerce.domain.blog.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.domain.blog.model.BlogCategory;
import com.atelie.ecommerce.domain.blog.model.BlogComment;
import com.atelie.ecommerce.domain.blog.model.BlogPost;
import com.atelie.ecommerce.domain.blog.model.BlogPostProduct;

/** Interface Repository (Port) para o sistema de Blog. */
public interface BlogRepository {

	// Artigos (Posts)
	BlogPost savePost(BlogPost post);

	Optional<BlogPost> findPostById(UUID postId);

	Optional<BlogPost> findPostBySlug(String slug);

	Page<BlogPost> findAllPosts(boolean activeOnly, Pageable pageable);

	Page<BlogPost> findPostsByCategory(UUID categoryId, boolean activeOnly, Pageable pageable);

	List<BlogPost> findPostsByCategoryList(UUID categoryId, boolean activeOnly);

	void deletePost(UUID postId);

	// Categorias (Categories)
	BlogCategory saveCategory(BlogCategory category);

	Optional<BlogCategory> findCategoryById(UUID categoryId);

	Optional<BlogCategory> findCategoryBySlug(String slug);

	Page<BlogCategory> findAllCategories(boolean activeOnly, Pageable pageable);

	List<BlogCategory> findAllCategories(boolean activeOnly); // Mantido para combos/listas simples

	List<BlogCategory> findCategoriesByParent(UUID parentId, boolean activeOnly);

	void deleteCategory(UUID categoryId);

	// Vinculação de Produtos
	void savePostProducts(UUID postId, List<BlogPostProduct> products);

	List<BlogPostProduct> findProductsByPost(UUID postId);

	void removeProductsFromPost(UUID postId);

	// Comentários
	BlogComment saveComment(BlogComment comment);

	Optional<BlogComment> findCommentById(UUID commentId);

	Page<BlogComment> findCommentsByPost(UUID postId, String status, Pageable pageable);

	Page<BlogComment> findAllComments(String status, Pageable pageable);

	void deleteComment(UUID commentId);
}

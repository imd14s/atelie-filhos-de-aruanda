package com.atelie.ecommerce.domain.blog.repository;

import com.atelie.ecommerce.domain.blog.model.BlogCategory;
import com.atelie.ecommerce.domain.blog.model.BlogComment;
import com.atelie.ecommerce.domain.blog.model.BlogPost;
import com.atelie.ecommerce.domain.blog.model.BlogPostProduct;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Interface Repository (Port) para o sistema de Blog.
 */
public interface BlogRepository {

    // Artigos (Posts)
    BlogPost savePost(BlogPost post);
    Optional<BlogPost> findPostById(UUID id);
    Optional<BlogPost> findPostBySlug(String slug);
    boolean existsPostBySlug(String slug);
    boolean existsPostBySlugAndIdNot(String slug, UUID id);
    Page<BlogPost> findAllPosts(boolean activeOnly, Pageable pageable);
    Page<BlogPost> findPostsByCategory(UUID categoryId, boolean activeOnly, Pageable pageable);
    List<BlogPost> findPostsByCategoryList(UUID categoryId, boolean activeOnly);
    Page<BlogPost> findPostsByCategorySlug(String slug, boolean activeOnly, Pageable pageable);
    void deletePost(UUID id);

    // Categorias (Categories)
    BlogCategory saveCategory(BlogCategory category);
    Optional<BlogCategory> findCategoryById(UUID id);
    Optional<BlogCategory> findCategoryBySlug(String slug);
    boolean existsCategoryBySlug(String slug);
    boolean existsCategoryBySlugAndIdNot(String slug, UUID id);
    List<BlogCategory> findAllCategories(boolean activeOnly);
    List<BlogCategory> findCategoriesByParent(UUID parentId, boolean activeOnly);
    void deleteCategory(UUID id);

    // Vinculação de Produtos
    void savePostProducts(UUID postId, List<BlogPostProduct> products);
    List<BlogPostProduct> findProductsByPost(UUID postId);
    void removeProductsFromPost(UUID postId);

    // Comentários
    BlogComment saveComment(BlogComment comment);
    Optional<BlogComment> findCommentById(UUID id);
    List<BlogComment> findCommentsByPost(UUID postId, String status);
    List<BlogComment> findAllComments(String status);
    void deleteComment(UUID id);
}

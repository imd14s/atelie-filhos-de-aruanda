package com.atelie.ecommerce.application.service.blog;

import com.atelie.ecommerce.api.blog.dto.*;
import com.atelie.ecommerce.api.config.DynamicConfigService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.api.common.exception.BusinessException;
import com.atelie.ecommerce.api.common.exception.DuplicateResourceException;
import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;
import com.atelie.ecommerce.domain.blog.model.BlogCategory;
import com.atelie.ecommerce.domain.blog.model.BlogComment;
import com.atelie.ecommerce.domain.blog.model.BlogPost;
import com.atelie.ecommerce.domain.blog.model.BlogPostProduct;
import com.atelie.ecommerce.domain.blog.repository.BlogRepository;
import com.atelie.ecommerce.domain.catalog.repository.ProductRepository;
import com.atelie.ecommerce.domain.catalog.repository.ProductVariantRepository;
import com.atelie.ecommerce.infrastructure.service.media.MediaStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BlogService {

    private final BlogRepository blogRepository;
    private final ProductRepository productRepository; // Para obter detalhes do produto
    private final ProductVariantRepository variantRepository;
    private final UserRepository userRepository; // Para obter o nome do autor do comentário
    private final MediaStorageService mediaStorageService;
    private final CommunicationService communicationService;
    private final DynamicConfigService configService;
    private final StaffNotificationService staffNotificationService;

    // --- Categorias ---
    @Transactional
    public BlogCategoryResponse createCategory(BlogCategoryRequest request) {
        if (request.getParentId() != null) {
            BlogCategory parent = blogRepository.findCategoryById(request.getParentId())
                    .orElseThrow(() -> new NotFoundException("Categoria pai não encontrada."));
            
            // Limit to 2 levels: If parent already has a parent, reject
            if (parent.getParentId() != null) {
                throw new BusinessException("A hierarquia de categorias do blog é limitada a 2 níveis.");
            }
        }

        BlogCategory category = BlogCategory.builder()
                .name(request.getName())
                .parentId(request.getParentId())
                .active(request.getActive() != null ? request.getActive() : true)
                .build();

        // Validação de Unicidade
        if (blogRepository.existsCategoryBySlug(category.getSlug())) {
            throw new DuplicateResourceException("Já existe uma categoria com este nome/slug.");
        }

        return mapToCategoryResponse(blogRepository.saveCategory(category));
    }

    @Transactional
    public BlogCategoryResponse updateCategory(UUID id, BlogCategoryRequest request) {
        BlogCategory category = blogRepository.findCategoryById(id)
                .orElseThrow(() -> new NotFoundException("Categoria não encontrada."));

        if (request.getParentId() != null && !request.getParentId().equals(category.getParentId())) {
            if (request.getParentId().equals(id)) {
                throw new BusinessException("Uma categoria não pode ser pai de si mesma.");
            }
            BlogCategory parent = blogRepository.findCategoryById(request.getParentId())
                    .orElseThrow(() -> new NotFoundException("Categoria pai não encontrada."));
            if (parent.getParentId() != null) {
                throw new BusinessException("A hierarquia de categorias do blog é limitada a 2 níveis.");
            }
            // Check if this category is a parent to others before making it a child
            List<BlogCategory> children = blogRepository.findCategoriesByParent(id, false);
            if (!children.isEmpty()) {
                throw new BusinessException("Esta categoria já possui subcategorias, não pode se tornar filha de outra.");
            }
        }

        category.setName(request.getName());
        category.setParentId(request.getParentId());
        if (request.getActive() != null) {
            category.setActive(request.getActive());
        }

        // Validação de Unicidade de Slug na atualização
        if (blogRepository.existsCategoryBySlugAndIdNot(category.getSlug(), id)) {
            throw new DuplicateResourceException("O nome informado gera um slug que já está em uso por outra categoria.");
        }

        return mapToCategoryResponse(blogRepository.saveCategory(category));
    }

    @Transactional(readOnly = true)
    public List<BlogCategoryResponse> listCategories(boolean activeOnly) {
        return blogRepository.findAllCategories(activeOnly).stream()
                .map(this::mapToCategoryResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public void deleteCategory(UUID id) {
        blogRepository.findCategoryById(id)
                .orElseThrow(() -> new NotFoundException("Categoria não encontrada."));
        
        // 1. Move articles directly linked to this category to "Outros"
        List<BlogPost> posts = blogRepository.findPostsByCategoryList(id, false);
        if (!posts.isEmpty()) {
            BlogCategory others = getOrCreateOthersCategory();
            for (BlogPost post : posts) {
                post.setCategoryId(others.getId());
                blogRepository.savePost(post);
            }
        }
        
        // 2. Make subcategories become parent categories (orphan them)
        List<BlogCategory> children = blogRepository.findCategoriesByParent(id, false);
        for (BlogCategory child : children) {
            child.setParentId(null);
            blogRepository.saveCategory(child);
        }

        blogRepository.deleteCategory(id);
    }

    private BlogCategory getOrCreateOthersCategory() {
        return blogRepository.findCategoryBySlug("outros")
                .orElseGet(() -> {
                    BlogCategory others = BlogCategory.builder()
                            .name("Outros")
                            .active(true)
                            .build();
                    return blogRepository.saveCategory(others);
                });
    }

    // --- Posts ---
    @Transactional
    public BlogPostResponse createPost(BlogPostRequest request) {
        log.info("DEBUG: Iniciando criação de post. Título: {}. Produtos recebidos: {}", 
                request.getTitle(), 
                request.getProducts() != null ? request.getProducts().size() : 0);
        
        if (request.getProducts() != null) {
            request.getProducts().forEach(p -> log.debug("  - Produto/Variante ID: {}", p.getProductId()));
        }

        blogRepository.findCategoryById(request.getCategoryId())
                .orElseThrow(() -> new NotFoundException("Categoria não encontrada."));

        String slug = BlogPost.generateSlug(request.getTitle());
        if (blogRepository.existsPostBySlug(slug)) {
            throw new DuplicateResourceException("Já existe um artigo com este título ou link (slug).");
        }

        BlogPost post = BlogPost.builder()
                .content(request.getContent())
                .coverImageUrl(request.getCoverImageUrl())
                .videoUrl(request.getVideoUrl())
                .categoryId(request.getCategoryId())
                .productId(request.getProductId())
                .active(request.getActive() != null ? request.getActive() : true)
                .build();
        
        // setTitle também gera o slug interno
        post.setTitle(request.getTitle());

        BlogPost savedPost = blogRepository.savePost(post);

        if (request.getProducts() != null && !request.getProducts().isEmpty()) {
            List<BlogPostProduct> postProducts = request.getProducts().stream()
                    .map(p -> BlogPostProduct.builder()
                            .postId(savedPost.getId())
                            .productId(p.getProductId())
                            .position(p.getPosition())
                            .build())
                    .collect(Collectors.toList());
            blogRepository.savePostProducts(savedPost.getId(), postProducts);
        }

        return getPostResponse(savedPost);
    }

    @Transactional
    public BlogPostResponse updatePost(UUID id, BlogPostRequest request) {
        log.info("DEBUG: Iniciando atualização de post ID: {}. Produtos recebidos: {}", 
                id, 
                request.getProducts() != null ? request.getProducts().size() : 0);
        
        if (request.getProducts() != null) {
            request.getProducts().forEach(p -> log.debug("  - Produto/Variante ID: {}", p.getProductId()));
        }

        BlogPost post = blogRepository.findPostById(id)
                .orElseThrow(() -> new NotFoundException("Artigo não encontrado."));

        if (!post.getCategoryId().equals(request.getCategoryId())) {
            blogRepository.findCategoryById(request.getCategoryId())
                    .orElseThrow(() -> new NotFoundException("Categoria não encontrada."));
        }

        // Validação de Unicidade
        String newSlug = BlogPost.generateSlug(request.getTitle());
        if (blogRepository.existsPostBySlugAndIdNot(newSlug, id)) {
            throw new DuplicateResourceException("Já existe outro artigo com este título ou link (slug).");
        }

        post.setTitle(request.getTitle());
        post.setContent(request.getContent());
        post.setCoverImageUrl(request.getCoverImageUrl());
        post.setVideoUrl(request.getVideoUrl());
        post.setCategoryId(request.getCategoryId());
        post.setProductId(request.getProductId());
        if (request.getActive() != null) {
            post.setActive(request.getActive());
        }

        BlogPost savedPost = blogRepository.savePost(post);

        if (request.getProducts() != null) {
            List<BlogPostProduct> postProducts = request.getProducts().stream()
                    .map(p -> BlogPostProduct.builder()
                            .postId(savedPost.getId())
                            .productId(p.getProductId())
                            .position(p.getPosition())
                            .build())
                    .collect(Collectors.toList());
            blogRepository.savePostProducts(savedPost.getId(), postProducts);
        }

        return getPostResponse(savedPost);
    }

    @Transactional(readOnly = true)
    public Page<BlogPostResponse> listPosts(String categorySlug, boolean activeOnly, Pageable pageable) {
        Page<BlogPost> posts;
        if (categorySlug != null && !categorySlug.isEmpty()) {
            posts = blogRepository.findPostsByCategorySlug(categorySlug, activeOnly, pageable);
        } else {
            posts = blogRepository.findAllPosts(activeOnly, pageable);
        }
        
        return posts.map(this::getPostResponse);
    }

    @Transactional(readOnly = true)
    public Page<BlogPostResponse> listPostsByCategory(UUID categoryId, Pageable pageable) {
        return blogRepository.findPostsByCategory(categoryId, true, pageable)
                .map(this::getPostResponse);
    }

    @Transactional(readOnly = true)
    public BlogPostResponse getPostBySlug(String slug) {
        BlogPost post = blogRepository.findPostBySlug(slug)
                .orElseThrow(() -> new NotFoundException("Artigo não encontrado."));
        return getPostResponse(post);
    }

    @Transactional
    public void deletePost(UUID id) {
        BlogPost post = blogRepository.findPostById(id)
                .orElseThrow(() -> new NotFoundException("Artigo não encontrado."));
        
        // Remove physical media (Cover Image)
        if (post.getCoverImageUrl() != null && !post.getCoverImageUrl().isEmpty()) {
            mediaStorageService.delete(post.getCoverImageUrl());
        }

        blogRepository.deletePost(id);
    }

    // --- Comentários ---
    @Transactional
    public BlogCommentResponse addComment(UUID userId, BlogCommentRequest request) {
        BlogPost post = blogRepository.findPostById(request.getPostId())
                .orElseThrow(() -> new NotFoundException("Artigo não encontrado."));

        BlogComment comment = BlogComment.builder()
                .postId(request.getPostId())
                .userId(userId)
                .content(request.getContent())
                .status("PENDING")
                .build();

        BlogComment savedComment = blogRepository.saveComment(comment);

        // Notificação Staff
        try {
            User author = userRepository.findById(userId).orElse(null);
            staffNotificationService.notifyStaff(
                StaffNotificationType.NEW_BLOG_COMMENT,
                java.util.Map.of(
                    "article_title", post.getTitle(),
                    "author_name", author != null ? author.getName() : "Anônimo",
                    "comment_content", comment.getContent()
                )
            );
        } catch (Exception e) {
            log.error("Erro ao notificar staff sobre novo comentário: {}", e.getMessage());
        }

        return mapToCommentResponse(savedComment);
    }

    @Transactional
    public BlogCommentResponse updateCommentStatus(UUID commentId, String status) {
        BlogComment comment = blogRepository.findCommentById(commentId)
                .orElseThrow(() -> new NotFoundException("Comentário não encontrado."));

        comment.setStatus(status);
        return mapToCommentResponse(blogRepository.saveComment(comment));
    }

    public List<BlogCommentResponse> listCommentsByPost(UUID postId, boolean approvedOnly) {
        String status = approvedOnly ? "APPROVED" : null;
        return blogRepository.findCommentsByPost(postId, status).stream()
                .map(this::mapToCommentResponse)
                .collect(Collectors.toList());
    }

    public List<BlogCommentResponse> listAllComments(String status) {
        return blogRepository.findAllComments(status).stream()
                .map(this::mapToCommentResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public void deleteComment(UUID id) {
        blogRepository.findCommentById(id)
                .orElseThrow(() -> new NotFoundException("Comentário não encontrado."));
        blogRepository.deleteComment(id);
    }

    @Transactional
    public BlogCommentResponse replyComment(UUID id, String reply) {
        BlogComment comment = blogRepository.findCommentById(id)
                .orElseThrow(() -> new NotFoundException("Comentário não encontrado."));

        BlogPost post = blogRepository.findPostById(comment.getPostId())
                .orElseThrow(() -> new NotFoundException("Artigo relacionado não encontrado."));

        comment.setReply(reply);
        comment.setRepliedAt(java.time.LocalDateTime.now());
        comment.setStatus("APPROVED"); // Automático ao responder

        BlogComment savedComment = blogRepository.saveComment(comment);

        // Envio de E-mail
        try {
            User user = userRepository.findById(comment.getUserId()).orElse(null);
            if (user != null && user.getEmail() != null) {
                String frontendUrl = configService.requireString("app.frontend-url");
                String articleLink = frontendUrl + "/blog/" + post.getSlug();
                
                java.util.Map<String, Object> context = new java.util.HashMap<>();
                context.put("user_name", user.getName());
                context.put("article_title", post.getTitle());
                context.put("article_link", articleLink);
                context.put("comment_content", comment.getContent());
                context.put("reply_content", reply);

                communicationService.sendAutomation(
                    com.atelie.ecommerce.domain.marketing.model.AutomationType.BLOG_COMMENT_REPLY,
                    user.getEmail(),
                    context
                );
            }
        } catch (Exception e) {
            log.error("Erro ao enviar e-mail de resposta de comentário: {}", e.getMessage());
        }

        return mapToCommentResponse(savedComment);
    }

    // --- Mappers Locais ---
    private BlogPostResponse getPostResponse(BlogPost post) {
        List<BlogPostProduct> dbProducts = blogRepository.findProductsByPost(post.getId());
        List<BlogPostProductDto> products = dbProducts.stream()
                .map(p -> {
                    BlogPostProductDto dto = BlogPostProductDto.builder()
                            .productId(p.getProductId())
                            .position(p.getPosition())
                            .build();
                    
                    // Tenta buscar como Produto Pai primeiro
                    var productOpt = productRepository.findById(p.getProductId());
                    if (productOpt.isPresent()) {
                        var product = productOpt.get();
                        dto.setName(product.getName());
                        dto.setPrice(product.getPrice());
                        dto.setImageUrl(product.getImageUrl());
                    } else {
                        // Se não encontrou, busca como Variante
                        variantRepository.findById(p.getProductId()).ifPresent(variant -> {
                            dto.setName(variant.getName());
                            dto.setPrice(variant.getPrice());
                            dto.setImageUrl(variant.getImageUrl());
                        });
                    }
                    
                    return dto;
                })
                .collect(Collectors.toList());

        return BlogPostResponse.builder()
                .id(post.getId())
                .title(post.getTitle())
                .slug(post.getSlug())
                .content(post.getContent())
                .coverImageUrl(post.getCoverImageUrl())
                .videoUrl(post.getVideoUrl())
                .categoryId(post.getCategoryId())
                .productId(post.getProductId())
                .active(post.getActive())
                .createdAt(post.getCreatedAt())
                .updatedAt(post.getUpdatedAt())
                .products(products)
                .build();
    }

    private BlogCategoryResponse mapToCategoryResponse(BlogCategory category) {
        return BlogCategoryResponse.builder()
                .id(category.getId())
                .name(category.getName())
                .slug(category.getSlug())
                .parentId(category.getParentId())
                .active(category.getActive())
                .createdAt(category.getCreatedAt())
                .updatedAt(category.getUpdatedAt())
                .build();
    }

    private BlogCommentResponse mapToCommentResponse(BlogComment comment) {
        var userOpt = userRepository.findById(comment.getUserId());
        String userName = userOpt.map(User::getName).orElse("Usuário Anonimo");
        String userPhotoUrl = userOpt.map(User::getPhotoUrl).orElse(null);
        
        var postOpt = blogRepository.findPostById(comment.getPostId());
        String postTitle = postOpt.map(BlogPost::getTitle).orElse("Artigo não encontrado");
        String postSlug = postOpt.map(BlogPost::getSlug).orElse("#");
                
        return BlogCommentResponse.builder()
                .id(comment.getId())
                .postId(comment.getPostId())
                .postTitle(postTitle)
                .postSlug(postSlug)
                .userId(comment.getUserId())
                .userName(userName)
                .userPhotoUrl(userPhotoUrl)
                .content(comment.getContent())
                .status(comment.getStatus())
                .createdAt(comment.getCreatedAt())
                .reply(comment.getReply())
                .repliedAt(comment.getRepliedAt())
                .build();
    }
}

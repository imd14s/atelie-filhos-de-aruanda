package com.atelie.ecommerce.api.blog;

import java.util.stream.Collectors;
import java.util.UUID;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.atelie.ecommerce.api.blog.mapper.BlogMapper;
import com.atelie.ecommerce.application.dto.blog.*;
import com.atelie.ecommerce.application.service.blog.BlogService;
import com.atelie.ecommerce.domain.blog.model.BlogPost;
import com.atelie.ecommerce.domain.blog.model.BlogPostProduct;

@RestController
@RequestMapping("/api/admin/blog")
@Tag(name = "Blog (Admin)", description = "Gerenciamento de posts, categorias entity moderação")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminBlogController {

    private final BlogService blogService;
    private final BlogMapper blogMapper;

    // --- Categorias ---
    @GetMapping("/categories")
    @Operation(summary = "Listar todas as categorias (incluindo inativas)")
    public ResponseEntity<Page<BlogCategoryResponse>> listCategories(
            @RequestParam(defaultValue = "false") boolean activeOnly,
            Pageable pageable) {
        return ResponseEntity.ok(blogService.listCategories(activeOnly, pageable)
                .map(blogMapper::toResponse));
    }

    @PostMapping("/categories")
    @Operation(summary = "Criar nova categoria")
    public ResponseEntity<BlogCategoryResponse> createCategory(@Valid @RequestBody BlogCategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(blogMapper.toResponse(
                blogService.createCategory(request.getName(), request.getParentId(), request.getActive())));
    }

    @PutMapping("/categories/{id}")
    @Operation(summary = "Atualizar categoria")
    public ResponseEntity<BlogCategoryResponse> updateCategory(
            @PathVariable UUID entityId, 
            @Valid @RequestBody BlogCategoryRequest request) {
        return ResponseEntity.ok(blogMapper.toResponse(
                blogService.updateCategory(id, request.getName(), request.getParentId(), request.getActive())));
    }

    @DeleteMapping("/categories/{id}")
    @Operation(summary = "Apagar categoria")
    public ResponseEntity<Void> deleteCategory(@PathVariable UUID entityId) {
        blogService.deleteCategory(id);
        return ResponseEntity.noContent().build();
    }

    // --- Artigos (Posts) ---
    @GetMapping("/posts")
    @Operation(summary = "Listar todos os artigos do blog (incluindo inativos)")
    public ResponseEntity<Page<BlogPostResponse>> listPosts(
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "false") boolean activeOnly,
            Pageable pageable) {
        return ResponseEntity.ok(blogService.listPosts(category, activeOnly, pageable)
                .map(p -> blogMapper.toResponse(p.post(), p.products().stream()
                        .map(dp -> BlogPostProductDto.builder()
                                .productId(dp.productId())
                                .position(dp.position())
                                .name(dp.name())
                                .price(dp.price())
                                .imageUrl(dp.imageUrl())
                                .build())
                        .collect(Collectors.toList()))));
    }

    @PostMapping("/posts")
    @Operation(summary = "Criar novo artigo")
    public ResponseEntity<BlogPostResponse> createPost(@Valid @RequestBody BlogPostRequest request) {
        BlogPost post = BlogPost.builder()
                .title(request.getTitle())
                .content(request.getContent())
                .coverImageUrl(request.getCoverImageUrl())
                .videoUrl(request.getVideoUrl())
                .categoryId(request.getCategoryId())
                .productId(request.getProductId())
                .active(request.getActive())
                .build();
        
        var detail = blogService.createPost(post, request.getProducts() != null ? 
                request.getProducts().stream()
                        .map(p -> BlogPostProduct.builder()
                                .productId(p.getProductId())
                                .position(p.getPosition())
                                .build())
                        .collect(Collectors.toList()) : null);

        return ResponseEntity.status(HttpStatus.CREATED).body(blogMapper.toResponse(detail.post(), detail.products().stream()
                .map(dp -> BlogPostProductDto.builder()
                        .productId(dp.productId())
                        .position(dp.position())
                        .name(dp.name())
                        .price(dp.price())
                        .imageUrl(dp.imageUrl())
                        .build())
                .collect(Collectors.toList())));
    }

    @PutMapping("/posts/{id}")
    @Operation(summary = "Atualizar artigo")
    public ResponseEntity<BlogPostResponse> updatePost(
            @PathVariable UUID entityId, 
            @Valid @RequestBody BlogPostRequest request) {
        BlogPost post = BlogPost.builder()
                .title(request.getTitle())
                .content(request.getContent())
                .coverImageUrl(request.getCoverImageUrl())
                .videoUrl(request.getVideoUrl())
                .categoryId(request.getCategoryId())
                .productId(request.getProductId())
                .active(request.getActive())
                .build();

        var detail = blogService.updatePost(id, post, request.getProducts() != null ? 
                request.getProducts().stream()
                        .map(p -> BlogPostProduct.builder()
                                .productId(p.getProductId())
                                .position(p.getPosition())
                                .build())
                        .collect(Collectors.toList()) : null);

        return ResponseEntity.ok(blogMapper.toResponse(detail.post(), detail.products().stream()
                .map(dp -> BlogPostProductDto.builder()
                        .productId(dp.productId())
                        .position(dp.position())
                        .name(dp.name())
                        .price(dp.price())
                        .imageUrl(dp.imageUrl())
                        .build())
                .collect(Collectors.toList())));
    }

    @DeleteMapping("/posts/{id}")
    @Operation(summary = "Apagar artigo")
    public ResponseEntity<Void> deletePost(@PathVariable UUID entityId) {
        blogService.deletePost(id);
        return ResponseEntity.noContent().build();
    }

    // --- Comentários (Moderação) ---
    @GetMapping("/comments")
    @Operation(summary = "Listar todos os comentários (com filtro opcional de status)")
    public ResponseEntity<Page<BlogCommentResponse>> listComments(
            @RequestParam(required = false) String status,
            Pageable pageable) {
        return ResponseEntity.ok(blogService.listAllComments(status, pageable)
                .map(c -> blogMapper.toResponse(c.comment(), c.userName(), c.userPhotoUrl(), c.postTitle())));
    }

    @PatchMapping("/comments/{id}/status")
    @Operation(summary = "Aprovar, rejeitar ou marcar comentário como pendente")
    public ResponseEntity<BlogCommentResponse> updateCommentStatus(
            @PathVariable UUID entityId, 
            @Valid @RequestBody BlogCommentStatusUpdateRequest request) {
        var detail = blogService.updateCommentStatus(id, request.getStatus());
        return ResponseEntity.ok(blogMapper.toResponse(detail.comment(), detail.userName(), detail.userPhotoUrl(), detail.postTitle()));
    }

    @DeleteMapping("/comments/{id}")
    @Operation(summary = "Apagar comentário")
    public ResponseEntity<Void> deleteComment(@PathVariable UUID entityId) {
        blogService.deleteComment(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/comments/{id}/replies")
    @Operation(summary = "Responder a um comentário")
    public ResponseEntity<BlogCommentResponse> replyComment(
            @PathVariable UUID entityId,
            @Valid @RequestBody BlogCommentReplyRequest request) {
        var detail = blogService.replyComment(id, request.getReply());
        return ResponseEntity.ok(blogMapper.toResponse(detail.comment(), detail.userName(), detail.userPhotoUrl(), detail.postTitle()));
    }
}

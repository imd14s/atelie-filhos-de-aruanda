package com.atelie.ecommerce.api.blog;

import com.atelie.ecommerce.api.blog.dto.*;
import com.atelie.ecommerce.application.service.blog.BlogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/blog")
@Tag(name = "Blog (Admin)", description = "Gerenciamento de posts, categorias e moderação")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminBlogController {

    private final BlogService blogService;

    // --- Categorias ---
    @GetMapping("/categories")
    @Operation(summary = "Listar todas as categorias (incluindo inativas)")
    public ResponseEntity<Page<BlogCategoryResponse>> listCategories(
            @RequestParam(defaultValue = "false") boolean activeOnly,
            Pageable pageable) {
        return ResponseEntity.ok(blogService.listCategories(activeOnly, pageable));
    }

    @PostMapping("/categories")
    @Operation(summary = "Criar nova categoria")
    public ResponseEntity<BlogCategoryResponse> createCategory(@jakarta.validation.Valid @RequestBody BlogCategoryRequest request) {
        return ResponseEntity.status(201).body(blogService.createCategory(request));
    }

    @PutMapping("/categories/{id}")
    @Operation(summary = "Atualizar categoria")
    public ResponseEntity<BlogCategoryResponse> updateCategory(
            @PathVariable UUID id, 
            @jakarta.validation.Valid @RequestBody BlogCategoryRequest request) {
        return ResponseEntity.ok(blogService.updateCategory(id, request));
    }

    @DeleteMapping("/categories/{id}")
    @Operation(summary = "Apagar categoria")
    public ResponseEntity<Void> deleteCategory(@PathVariable UUID id) {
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
        return ResponseEntity.ok(blogService.listPosts(category, activeOnly, pageable));
    }

    @PostMapping("/posts")
    @Operation(summary = "Criar novo artigo")
    public ResponseEntity<BlogPostResponse> createPost(@jakarta.validation.Valid @RequestBody BlogPostRequest request) {
        return ResponseEntity.status(201).body(blogService.createPost(request));
    }

    @PutMapping("/posts/{id}")
    @Operation(summary = "Atualizar artigo")
    public ResponseEntity<BlogPostResponse> updatePost(
            @PathVariable UUID id, 
            @jakarta.validation.Valid @RequestBody BlogPostRequest request) {
        return ResponseEntity.ok(blogService.updatePost(id, request));
    }

    @DeleteMapping("/posts/{id}")
    @Operation(summary = "Apagar artigo")
    public ResponseEntity<Void> deletePost(@PathVariable UUID id) {
        blogService.deletePost(id);
        return ResponseEntity.noContent().build();
    }

    // --- Comentários (Moderação) ---
    @GetMapping("/comments")
    @Operation(summary = "Listar todos os comentários (com filtro opcional de status)")
    public ResponseEntity<Page<BlogCommentResponse>> listComments(
            @RequestParam(required = false) String status,
            Pageable pageable) {
        return ResponseEntity.ok(blogService.listAllComments(status, pageable));
    }

    @PatchMapping("/comments/{id}/status")
    @Operation(summary = "Aprovar, rejeitar ou marcar comentário como pendente")
    public ResponseEntity<BlogCommentResponse> updateCommentStatus(
            @PathVariable UUID id, 
            @RequestBody BlogCommentStatusUpdateRequest request) {
        return ResponseEntity.ok(blogService.updateCommentStatus(id, request.getStatus()));
    }

    @DeleteMapping("/comments/{id}")
    @Operation(summary = "Apagar comentário")
    public ResponseEntity<Void> deleteComment(@PathVariable UUID id) {
        blogService.deleteComment(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/comments/{id}/reply")
    @Operation(summary = "Responder a um comentário")
    public ResponseEntity<BlogCommentResponse> replyComment(
            @PathVariable UUID id,
            @jakarta.validation.Valid @RequestBody BlogCommentReplyRequest request) {
        return ResponseEntity.ok(blogService.replyComment(id, request.getReply()));
    }
}

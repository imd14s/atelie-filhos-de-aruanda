package com.atelie.ecommerce.api.blog;

import com.atelie.ecommerce.api.blog.dto.*;
import com.atelie.ecommerce.application.service.blog.BlogService;
import com.atelie.ecommerce.application.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/blog")
@Tag(name = "Blog (Public)", description = "Endpoints públicos do Blog")
@RequiredArgsConstructor
public class BlogController {

    private final BlogService blogService;

    @GetMapping("/categories")
    @Operation(summary = "Listar categorias ativas do blog")
    public ResponseEntity<List<BlogCategoryResponse>> listCategories() {
        return ResponseEntity.ok(blogService.listCategories(true));
    }

    @GetMapping("/posts")
    @Operation(summary = "Listar artigos ativos do blog")
    public ResponseEntity<Page<BlogPostResponse>> listPosts(
            @RequestParam(required = false) String category,
            Pageable pageable) {
        return ResponseEntity.ok(blogService.listPosts(category, true, pageable));
    }

    @GetMapping("/posts/{id}")
    @Operation(summary = "Buscar artigo por ID")
    public ResponseEntity<BlogPostResponse> getPostById(@PathVariable UUID id) {
        return ResponseEntity.ok(blogService.getPostById(id));
    }

    @GetMapping("/posts/{postId}/comments")
    @Operation(summary = "Listar comentários aprovados de um artigo")
    public ResponseEntity<Page<BlogCommentResponse>> listComments(
            @PathVariable UUID postId,
            Pageable pageable) {
        return ResponseEntity.ok(blogService.listCommentsByPost(postId, true, pageable));
    }

    @PostMapping("/posts/{postId}/comments")
    @Operation(summary = "Adicionar um comentário a um artigo (Requer autenticação)")
    @org.springframework.security.access.prepost.PreAuthorize("isAuthenticated()")
    public ResponseEntity<BlogCommentResponse> addComment(
            @PathVariable UUID postId,
            @RequestBody BlogCommentRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        
        UUID userId = UUID.fromString(principal.getId());
        
        request.setPostId(postId);
        return ResponseEntity.ok(blogService.addComment(userId, request));
    }
}

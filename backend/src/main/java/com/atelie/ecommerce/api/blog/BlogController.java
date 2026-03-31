package com.atelie.ecommerce.api.blog;

import com.atelie.ecommerce.api.blog.dto.BlogCategoryResponse;
import com.atelie.ecommerce.api.blog.dto.BlogCommentRequest;
import com.atelie.ecommerce.api.blog.dto.BlogCommentResponse;
import com.atelie.ecommerce.api.blog.dto.BlogPostResponse;
import com.atelie.ecommerce.application.service.blog.BlogService;
import com.atelie.ecommerce.infrastructure.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/blog")
@CrossOrigin("*")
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
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        List<BlogPostResponse> posts = blogService.listPosts(true);
        int start = Math.min((int) PageRequest.of(page, size).getOffset(), posts.size());
        int end = Math.min((start + size), posts.size());
        
        return ResponseEntity.ok(new PageImpl<>(
                posts.subList(start, end),
                PageRequest.of(page, size),
                posts.size()
        ));
    }

    @GetMapping("/posts/category/{categoryId}")
    @Operation(summary = "Listar artigos ativos por categoria")
    public ResponseEntity<Page<BlogPostResponse>> listPostsByCategory(
            @PathVariable UUID categoryId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        List<BlogPostResponse> posts = blogService.listPostsByCategory(categoryId);
        int start = Math.min((int) PageRequest.of(page, size).getOffset(), posts.size());
        int end = Math.min((start + size), posts.size());
        
        return ResponseEntity.ok(new PageImpl<>(
                posts.subList(start, end),
                PageRequest.of(page, size),
                posts.size()
        ));
    }

    @GetMapping("/posts/{slug}")
    @Operation(summary = "Buscar artigo por slug")
    public ResponseEntity<BlogPostResponse> getPostBySlug(@PathVariable String slug) {
        return ResponseEntity.ok(blogService.getPostBySlug(slug));
    }

    @GetMapping("/posts/{postId}/comments")
    @Operation(summary = "Listar comentários aprovados de um artigo")
    public ResponseEntity<List<BlogCommentResponse>> listComments(@PathVariable UUID postId) {
        return ResponseEntity.ok(blogService.listCommentsByPost(postId, true));
    }

    @PostMapping("/posts/{postId}/comments")
    @Operation(summary = "Adicionar um comentário a um artigo (Requer autenticação)")
    public ResponseEntity<BlogCommentResponse> addComment(
            @PathVariable UUID postId,
            @RequestBody BlogCommentRequest request,
            Authentication authentication) {
        
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        UUID userId = UUID.fromString(principal.getId());
        
        request.setPostId(postId);
        return ResponseEntity.ok(blogService.addComment(userId, request));
    }
}

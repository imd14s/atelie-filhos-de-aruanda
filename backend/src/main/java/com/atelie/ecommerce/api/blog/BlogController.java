package com.atelie.ecommerce.api.blog;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.api.blog.mapper.BlogMapper;
import com.atelie.ecommerce.application.dto.blog.*;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.blog.BlogService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;





@RestController
@RequestMapping("/api/blog")
@Tag(name = "Blog (Public)", description = "Endpoints públicos do Blog")
@RequiredArgsConstructor
public class BlogController {

    private final BlogService blogService;
    private final BlogMapper blogMapper;

    @GetMapping("/categories")
    @Operation(summary = "Listar categorias ativas do blog")
    public ResponseEntity<List<BlogCategoryResponse>> listCategories() {
        return ResponseEntity.ok(blogService.listCategories(true).stream()
                .map(blogMapper::toResponse)
                .collect(Collectors.toList()));
    }

    @GetMapping("/posts")
    @Operation(summary = "Listar artigos ativos do blog")
    public ResponseEntity<Page<BlogPostResponse>> listPosts(
            @RequestParam(required = false) String category,
            Pageable pageable) {
        return ResponseEntity.ok(blogService.listPosts(category, true, pageable)
                .map(detail -> blogMapper.toResponse(detail.post(), detail.products().stream()
                        .map(p -> BlogPostProductDto.builder()
                                .productId(p.productId())
                                .position(p.position())
                                .name(p.name())
                                .price(p.price())
                                .imageUrl(p.imageUrl())
                                .build())
                        .collect(Collectors.toList()))));
    }

    @GetMapping("/posts/{id}")
    @Operation(summary = "Buscar artigo por ID")
    public ResponseEntity<BlogPostResponse> getPostById(@PathVariable UUID id) {
        var detail = blogService.getPostById(id);
        return ResponseEntity.ok(blogMapper.toResponse(detail.post(), detail.products().stream()
                .map(p -> BlogPostProductDto.builder()
                        .productId(p.productId())
                        .position(p.position())
                        .name(p.name())
                        .price(p.price())
                        .imageUrl(p.imageUrl())
                        .build())
                .collect(Collectors.toList())));
    }

    @GetMapping("/posts/slug/{slug}")
    @Operation(summary = "Buscar artigo por slug")
    public ResponseEntity<BlogPostResponse> getPostBySlug(@PathVariable String slug) {
        var detail = blogService.getPostBySlug(slug);
        return ResponseEntity.ok(blogMapper.toResponse(detail.post(), detail.products().stream()
                .map(p -> BlogPostProductDto.builder()
                        .productId(p.productId())
                        .position(p.position())
                        .name(p.name())
                        .price(p.price())
                        .imageUrl(p.imageUrl())
                        .build())
                .collect(Collectors.toList())));
    }

    @GetMapping("/posts/{postId}/comments")
    @Operation(summary = "Listar comentários aprovados de um artigo")
    public ResponseEntity<Page<BlogCommentResponse>> listComments(
            @PathVariable UUID postId,
            Pageable pageable) {
        return ResponseEntity.ok(blogService.listCommentsByPost(postId, true, pageable)
                .map(c -> blogMapper.toResponse(c.comment(), c.userName(), c.userPhotoUrl(), c.postTitle())));
    }

    @PostMapping("/posts/{postId}/comments")
    @Operation(summary = "Adicionar um comentário a um artigo (Requer autenticação)")
    @org.springframework.security.access.prepost.PreAuthorize("isAuthenticated()")
    public ResponseEntity<BlogCommentResponse> addComment(
            @PathVariable UUID postId,
            @RequestBody BlogCommentRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        
        UUID userId = UUID.fromString(principal.getId());
        var detail = blogService.addComment(userId, postId, request.getContent());
        
        return ResponseEntity.ok(blogMapper.toResponse(detail.comment(), detail.userName(), detail.userPhotoUrl(), detail.postTitle()));
    }
}

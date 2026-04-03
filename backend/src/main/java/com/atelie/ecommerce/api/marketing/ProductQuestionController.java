package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.api.marketing.dto.ProductQuestionResponse;
import com.atelie.ecommerce.application.service.marketing.ProductQuestionService;
import com.atelie.ecommerce.domain.marketing.model.ProductQuestion;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/questions")
@RequiredArgsConstructor
public class ProductQuestionController {

    private final ProductQuestionService questionService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public List<ProductQuestionResponse> getMyQuestions(Authentication authentication) {
        UUID userId = getAuthenticatedUserId(authentication);
        return questionService.findByUserId(userId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @GetMapping("/product/{productId}")
    public List<ProductQuestionResponse> getProductQuestions(@PathVariable UUID productId) {
        return questionService.findByProductId(productId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ProductQuestionResponse> askQuestion(@RequestBody QuestionRequest request, Authentication authentication) {
        UUID authUserId = getAuthenticatedUserId(authentication);
        
        ProductQuestion question = questionService.askQuestion(request.productId(), authUserId, request.question());
        return ResponseEntity.ok(toResponse(question));
    }

    private ProductQuestionResponse toResponse(ProductQuestion domain) {
        if (domain == null) return null;
        return new ProductQuestionResponse(
                domain.getId(),
                domain.getProductId(),
                domain.getUserId(),
                domain.getUserName(),
                domain.getQuestion(),
                domain.getAnswer(),
                domain.getStatus(),
                domain.getCreatedAt(),
                domain.getUpdatedAt()
        );
    }
    
    private UUID getAuthenticatedUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || authentication.getName() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuário não autenticado.");
        }
        return UUID.fromString(authentication.getName());
    }

    public record QuestionRequest(UUID productId, String question) {
    }
}

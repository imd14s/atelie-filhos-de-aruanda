package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.api.marketing.dto.ProductQuestionResponse;
import com.atelie.ecommerce.application.service.marketing.ProductQuestionService;
import com.atelie.ecommerce.domain.marketing.model.ProductQuestion;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/questions")
@RequiredArgsConstructor
public class ProductQuestionController {

    private final ProductQuestionService questionService;

    @GetMapping
    public List<ProductQuestionResponse> getMyQuestions(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new RuntimeException("User not authenticated");
        }
        UUID userId = UUID.fromString(authentication.getName());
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
    public ResponseEntity<ProductQuestionResponse> askQuestion(@RequestBody QuestionRequest request, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401).build();
        }
        UUID authUserId = UUID.fromString(authentication.getName());
        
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

    public record QuestionRequest(UUID productId, String question) {
    }
}

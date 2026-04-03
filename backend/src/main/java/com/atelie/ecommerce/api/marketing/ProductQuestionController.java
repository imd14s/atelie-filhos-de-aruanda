package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.api.marketing.dto.ProductQuestionRequest;
import com.atelie.ecommerce.api.marketing.dto.ProductQuestionResponse;
import com.atelie.ecommerce.api.marketing.mapper.ProductQuestionMapper;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.marketing.ProductQuestionService;
import com.atelie.ecommerce.domain.marketing.model.ProductQuestion;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/questions")
@RequiredArgsConstructor
public class ProductQuestionController {

    private final ProductQuestionService questionService;
    private final ProductQuestionMapper mapper;
  
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public List<ProductQuestionResponse> getMyQuestions(@AuthenticationPrincipal UserPrincipal principal) {
        UUID userId = UUID.fromString(principal.getId());
        return questionService.findByUserId(userId).stream()
                .map(mapper::toResponse)
                .collect(java.util.stream.Collectors.toList());
    }
  
    @GetMapping("/product/{productId}")
    public List<ProductQuestionResponse> getProductQuestions(@PathVariable UUID productId) {
        return questionService.findByProductId(productId).stream()
                .map(mapper::toResponse)
                .collect(java.util.stream.Collectors.toList());
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ProductQuestionResponse> askQuestion(
            @RequestBody ProductQuestionRequest request, 
            @AuthenticationPrincipal UserPrincipal principal) {
        UUID authUserId = UUID.fromString(principal.getId());
        
        ProductQuestion question = questionService.askQuestion(request.productId(), authUserId, request.question());
        return ResponseEntity.ok(mapper.toResponse(question));
    }
}

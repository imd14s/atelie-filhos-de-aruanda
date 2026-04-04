package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.api.marketing.dto.ProductQuestionRequest;
import com.atelie.ecommerce.api.marketing.dto.ProductQuestionResponse;
import com.atelie.ecommerce.api.marketing.mapper.ProductQuestionMapper;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.marketing.ProductQuestionService;
import com.atelie.ecommerce.domain.marketing.model.ProductQuestion;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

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
            @Valid @RequestBody ProductQuestionRequest request, 
            @AuthenticationPrincipal UserPrincipal principal) {
        UUID authUserId = UUID.fromString(principal.getId());
        
        ProductQuestion question = questionService.askQuestion(request.productId(), authUserId, request.question());
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(question));
    }
}

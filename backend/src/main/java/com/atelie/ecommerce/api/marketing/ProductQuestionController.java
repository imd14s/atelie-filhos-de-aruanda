package com.atelie.ecommerce.api.marketing;

import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.api.marketing.mapper.ProductQuestionMapper;
import com.atelie.ecommerce.application.dto.marketing.ProductQuestionRequest;
import com.atelie.ecommerce.application.dto.marketing.ProductQuestionResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.marketing.ProductQuestionService;
import com.atelie.ecommerce.domain.marketing.model.ProductQuestion;

import lombok.RequiredArgsConstructor;




@RestController
@RequestMapping("/api/questions")
@RequiredArgsConstructor
public class ProductQuestionController {

    private final ProductQuestionService questionService;
    private final ProductQuestionMapper mapper;
  
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public Page<ProductQuestionResponse> getMyQuestions(
            @AuthenticationPrincipal UserPrincipal principal,
            Pageable pageable) {
        UUID userId = UUID.fromString(principal.getId());
        return questionService.findByUserId(userId, pageable).map(mapper::toResponse);
    }
  
    @GetMapping("/product/{productId}")
    public Page<ProductQuestionResponse> getProductQuestions(
            @PathVariable UUID productId,
            Pageable pageable) {
        return questionService.findByProductId(productId, pageable).map(mapper::toResponse);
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

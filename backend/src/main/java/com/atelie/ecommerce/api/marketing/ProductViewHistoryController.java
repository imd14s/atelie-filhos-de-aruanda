package com.atelie.ecommerce.api.marketing;

import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.api.catalog.product.mapper.ProductResponseMapper;
import com.atelie.ecommerce.application.dto.marketing.HistoryRequest;
import com.atelie.ecommerce.application.dto.marketing.ProductViewHistoryResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.marketing.ProductViewHistoryService;





/**
 * Controller para gestão do histórico de visualização de produtos.
 * Todos os endpoints requerem autenticação via @PreAuthorize.
 */
@RestController
@RequestMapping("/api/history")
@PreAuthorize("isAuthenticated()")
public class ProductViewHistoryController {

    private final ProductViewHistoryService historyService;
    private final ProductResponseMapper productMapper;

    public ProductViewHistoryController(ProductViewHistoryService historyService,
            ProductResponseMapper productMapper) {
        this.historyService = historyService;
        this.productMapper = productMapper;
    }

    /**
     * Retorna o histórico de produtos visualizados pelo usuário autenticado.
     * @param authentication Objeto de autenticação do Spring Security.
     * @return Lista de registros de visualização com os dados do produto.
     */
    @GetMapping("/my")
    public Page<ProductViewHistoryResponse> getMyHistory(
            @AuthenticationPrincipal UserPrincipal principal,
            Pageable pageable) {
        UUID userId = UUID.fromString(principal.getId());
        return historyService.getFullHistoryByUserId(userId, pageable)
                .map(record -> new ProductViewHistoryResponse(
                        record.userId(),
                        record.productId(),
                        productMapper.toResponse(record.product()),
                        record.viewedAt()
                ));
    }

    /**
     * Registra uma visualização de produto pelo usuário autenticado.
     * @param request DTO com o ID do produto visualizado.
     * @param authentication Objeto de autenticação do Spring Security.
     * @return O registro de visualização criado com os dados do produto.
     */
    @PostMapping
    public ResponseEntity<ProductViewHistoryResponse> recordView(@Valid @RequestBody HistoryRequest request, @AuthenticationPrincipal UserPrincipal principal) {
        UUID userId = UUID.fromString(principal.getId());
        var record = historyService.recordViewWithProduct(userId, request.productId());
        return ResponseEntity.status(HttpStatus.CREATED).body(new ProductViewHistoryResponse(
            record.userId(),
            record.productId(),
            productMapper.toResponse(record.product()),
            record.viewedAt()
        ));
    }

    /**
     * Limpa todo o histórico de visualizações do usuário autenticado.
     * @param authentication Objeto de autenticação do Spring Security.
     * @return 204 No Content se a limpeza foi bem sucedida.
     */
    @DeleteMapping("/my")
    public ResponseEntity<Void> clearHistory(@AuthenticationPrincipal UserPrincipal principal) {
        UUID userId = UUID.fromString(principal.getId());
        historyService.clearHistory(userId);
        return ResponseEntity.noContent().build();
    }

}

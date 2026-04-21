package com.atelie.ecommerce.application.service.marketing;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.marketing.ProductViewHistory;
import com.atelie.ecommerce.domain.marketing.ProductViewHistoryGateway;

import lombok.RequiredArgsConstructor;

/**
 * Serviço de aplicação para gestão do histórico de visualização de produtos.
 * Segue a Clean Architecture, mediando o acesso entre a API e o Gateway de domínio.
 */
@Service
@RequiredArgsConstructor
public class ProductViewHistoryService {

    private final ProductViewHistoryGateway historyGateway;
    private final com.atelie.ecommerce.domain.catalog.gateway.ProductGateway productGateway;

    /**
     * Busca o histórico de visualização completo (hidratado) de um usuário.
     * Resolve o problema N+1 realizando buscas em lote dos produtos.
     * 
     * @param userId ID do usuário autenticado.
     * @return Lista de registros enriquecidos com dados do produto.
     */
    @Transactional(readOnly = true)
    public Page<com.atelie.ecommerce.domain.marketing.ProductViewHistoryRecord> getFullHistoryByUserId(UUID userId, Pageable pageable) {
        var recordsPage = historyGateway.findByUserIdOrderByViewedAtDesc(userId, pageable);
        if (recordsPage.isEmpty()) return Page.empty();
  
        var records = recordsPage.getContent();
 
        var productIds = records.stream()
                .map(com.atelie.ecommerce.domain.marketing.ProductViewHistory::productId)
                .distinct()
                .toList();
 
        var products = productGateway.findAllById(productIds);
        var productMap = products.stream()
                .collect(java.util.stream.Collectors.toMap(com.atelie.ecommerce.domain.catalog.model.Product::getId, p -> p));
 
        return recordsPage.map(history -> new com.atelie.ecommerce.domain.marketing.ProductViewHistoryRecord(
                        history.userId(),
                        history.productId(),
                        productMap.get(history.productId()),
                        history.viewedAt()
                ));
    }
 
    /**
     * Busca o histórico de visualização de produtos de um usuário.
     * @param userId ID do usuário autenticado.
     * @return Lista de modelos de domínio do histórico.
     */
    @Transactional(readOnly = true)
    public List<ProductViewHistory> getHistoryByUserId(UUID userId) {
        return historyGateway.findByUserIdOrderByViewedAtDesc(userId);
    }

    /**
     * Registra uma nova visualização e retorna o registro hidratado com os dados do produto.
     * 
     * @param userId ID do usuário autenticado.
     * @param productId ID do produto visualizado.
     * @return O registro de visualização enriquecido.
     */
    @Transactional
    public com.atelie.ecommerce.domain.marketing.ProductViewHistoryRecord recordViewWithProduct(UUID userId, UUID productId) {
        var saved = historyGateway.save(userId, productId);
        var product = productGateway.findById(productId)
                .orElse(null); // Caso o produto tenha sido deletado logo após a visualização
 
        return new com.atelie.ecommerce.domain.marketing.ProductViewHistoryRecord(
                saved.userId(),
                saved.productId(),
                product,
                saved.viewedAt()
        );
    }
 
    /**
     * Registra uma nova visualização de produto.
     * @param userId ID do usuário autenticado.
     * @param productId ID do produto visualizado.
     * @return O registro de visualização salvo.
     */
    @Transactional
    public ProductViewHistory recordView(UUID userId, UUID productId) {
        return historyGateway.save(userId, productId);
    }

    /**
     * Limpa todo o histórico de visualização de um usuário.
     * @param userId ID do usuário autenticado.
     */
    @Transactional
    public void clearHistory(UUID userId) {
        historyGateway.deleteAllByUserId(userId);
    }
}

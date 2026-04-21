package com.atelie.ecommerce.application.scheduler;

import java.time.OffsetDateTime;
import java.util.List;

import com.atelie.ecommerce.domain.media.MediaStorageProvider;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Slf4j
public class DocumentRetentionScheduler {

private final OrderRepository orderRepository;
private final MediaStorageProvider storageProvider;

public DocumentRetentionScheduler(OrderRepository orderRepository, MediaStorageProvider storageProvider) {
    this.orderRepository = orderRepository;
    this.storageProvider = storageProvider;
}

/**
 * Executa todo dia às 03:00 AM
 */
@Scheduled(cron = "0 0 3 * * *")
@Transactional
public void cleanupExpiredDocuments() {
    log.info("Iniciando limpeza programada de documentos expirados...");

    List<Order> expiredOrders = orderRepository.findOrdersWithExpiredDocuments(OffsetDateTime.now());

    for (Order order : expiredOrders) {
        try {
            deleteFileIfPresent(order.getLabelUrlMe());
            deleteFileIfPresent(order.getLabelUrlCustom());
            deleteFileIfPresent(order.getInvoiceUrl());

            order.setLabelUrlMe(null);
            order.setLabelUrlCustom(null);
            order.setInvoiceUrl(null);
            order.setDocumentExpiryDate(null);

            orderRepository.save(order);
            log.info("Documentos limpos para o pedido: {}", order.getId());
        } catch (Exception e) {
            log.error("Erro ao limpar documentos do pedido {}", order.getId(), e);
        }
    }
}

private void deleteFileIfPresent(String url) {
    if (url != null) {
        String publicId = storageProvider.extractPublicId(url);
        storageProvider.deleteByPublicId(publicId);
    }
}
}

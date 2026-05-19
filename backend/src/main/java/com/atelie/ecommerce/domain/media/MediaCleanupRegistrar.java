package com.atelie.ecommerce.domain.media;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class MediaCleanupRegistrar {

    private static final Logger log = LoggerFactory.getLogger(MediaCleanupRegistrar.class);

    private final MediaGateway mediaGateway;
    private final TransactionTemplate requiresNewTemplate;

    public MediaCleanupRegistrar(MediaGateway mediaGateway, TransactionTemplate transactionTemplate) {
        this.mediaGateway = mediaGateway;
        this.requiresNewTemplate = new TransactionTemplate(transactionTemplate.getTransactionManager());
        this.requiresNewTemplate.setPropagationBehavior(Propagation.REQUIRES_NEW.value());
    }

    public void scheduleCleanup(Collection<String> urls) {
        if (urls == null || urls.isEmpty()) {
            return;
        }
        final Set<String> snapshot = new HashSet<>(urls);

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    runCleanupInNewTransaction(snapshot);
                }
            });
        } else {
            runCleanupInNewTransaction(snapshot);
        }
    }

    private void runCleanupInNewTransaction(Set<String> urls) {
        requiresNewTemplate.executeWithoutResult(status -> runCleanup(urls));
    }

    private void runCleanup(Set<String> urls) {
        for (String url : urls) {
            try {
                mediaGateway.delete(url);
            } catch (Exception exception) {
                log.warn("Falha ao remover mídia '{}' do storage: {}", url, exception.getMessage());
            }
        }
    }
}

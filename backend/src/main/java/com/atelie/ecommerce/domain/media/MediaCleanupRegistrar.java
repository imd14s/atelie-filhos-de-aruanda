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

/**
 * Agenda a remoção física de arquivos de mídia órfãos do storage (Local/S3).
 *
 * <p>Chamadas dentro de uma transação ativa são adiadas para {@code afterCommit}
 * — isso evita {@code TransientPropertyValueException} que ocorre quando o
 * Hibernate flusha enquanto entidades referenciam um {@code ProductEntity} já
 * marcado como removido. Fora de transação, a limpeza é executada imediatamente
 * em uma nova transação ({@code REQUIRES_NEW}).
 *
 * <p>A limpeza é best-effort: falhas individuais por URL são logadas em
 * {@code WARN} mas não interrompem o lote nem propagam exceção ao chamador.
 */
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

    /**
     * Agenda a remoção das URLs informadas após o commit da transação atual.
     *
     * @param urls URLs do storage a apagar. Conjunto/Collection vazio ou nulo é no-op.
     */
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

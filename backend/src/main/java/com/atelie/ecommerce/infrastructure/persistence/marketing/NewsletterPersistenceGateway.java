package com.atelie.ecommerce.infrastructure.persistence.marketing;

import com.atelie.ecommerce.domain.marketing.gateway.NewsletterGateway;
import com.atelie.ecommerce.domain.marketing.model.NewsletterSubscriber;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.NewsletterSubscriberEntity;
import com.atelie.ecommerce.infrastructure.persistence.marketing.mapper.NewsletterPersistenceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/**
 * Implementação do Gateway de Newsletter utilizando JPA para persistência.
 * Desacopla o domínio da infraestrutura de banco de dados.
 */
@Component
@RequiredArgsConstructor
public class NewsletterPersistenceGateway implements NewsletterGateway {

    private final JpaNewsletterSubscriberRepository repository;
    private final NewsletterPersistenceMapper mapper;

    @Override
    public Optional<NewsletterSubscriber> findByEmail(String email) {
        return repository.findByEmail(email).map(mapper::toDomain);
    }

    @Override
    public Optional<NewsletterSubscriber> findByVerificationToken(String token) {
        return repository.findByVerificationToken(token).map(mapper::toDomain);
    }

    @Override
    public Page<NewsletterSubscriber> findAll(Pageable pageable) {
        return repository.findAll(pageable).map(mapper::toDomain);
    }

    @Override
    public boolean existsById(UUID id) {
        return repository.existsById(id);
    }

    @Override
    public void deleteById(UUID id) {
        repository.deleteById(id);
    }

    @Override
    public NewsletterSubscriber save(NewsletterSubscriber subscriber) {
        NewsletterSubscriberEntity entity = mapper.toEntity(subscriber);
        return mapper.toDomain(repository.save(entity));
    }

    @Override
    public void deleteAll() {
        repository.deleteAll();
    }

    @Override
    public long count() {
        return repository.count();
    }

    @Override
    public long countByEmailVerifiedTrue() {
        return repository.countByEmailVerifiedTrue();
    }

    // --- Métodos de Transição ---

    @Override
    public Optional<NewsletterSubscriberEntity> findEntityByEmail(String email) {
        return repository.findByEmail(email);
    }

    @Override
    public Optional<NewsletterSubscriberEntity> findEntityByVerificationToken(String token) {
        return repository.findByVerificationToken(token);
    }

    @Override
    public NewsletterSubscriberEntity save(NewsletterSubscriberEntity entity) {
        return repository.save(entity);
    }
}

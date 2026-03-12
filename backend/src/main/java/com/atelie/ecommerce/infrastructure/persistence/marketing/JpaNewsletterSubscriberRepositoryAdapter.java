package com.atelie.ecommerce.infrastructure.persistence.marketing;

import com.atelie.ecommerce.domain.marketing.model.NewsletterSubscriber;
import com.atelie.ecommerce.domain.marketing.repository.NewsletterSubscriberRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.NewsletterSubscriberEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class JpaNewsletterSubscriberRepositoryAdapter implements NewsletterSubscriberRepository {

    private final JpaNewsletterSubscriberRepository jpaRepository;

    @Override
    public Optional<NewsletterSubscriber> findByEmail(String email) {
        return jpaRepository.findByEmail(email).map(this::toDomain);
    }

    @Override
    public Optional<NewsletterSubscriber> findByVerificationToken(String token) {
        return jpaRepository.findByVerificationToken(token).map(this::toDomain);
    }

    @Override
    public Page<NewsletterSubscriber> findAll(Pageable pageable) {
        return jpaRepository.findAll(pageable).map(this::toDomain);
    }

    @Override
    public boolean existsById(UUID id) {
        return jpaRepository.existsById(id);
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    @Override
    public NewsletterSubscriber save(NewsletterSubscriber subscriber) {
        NewsletterSubscriberEntity entity = toEntity(subscriber);
        return toDomain(jpaRepository.save(entity));
    }

    @Override
    public void deleteAll() {
        jpaRepository.deleteAll();
    }

    @Override
    public long count() {
        return jpaRepository.count();
    }

    private NewsletterSubscriber toDomain(NewsletterSubscriberEntity entity) {
        return NewsletterSubscriber.builder()
                .id(entity.getId())
                .email(entity.getEmail())
                .emailVerified(entity.getEmailVerified())
                .verificationToken(entity.getVerificationToken())
                .active(entity.getActive())
                .subscribedAt(entity.getSubscribedAt())
                .build();
    }

    private NewsletterSubscriberEntity toEntity(NewsletterSubscriber domain) {
        return NewsletterSubscriberEntity.builder()
                .id(domain.getId())
                .email(domain.getEmail())
                .emailVerified(domain.getEmailVerified())
                .verificationToken(domain.getVerificationToken())
                .active(domain.getActive())
                .subscribedAt(domain.getSubscribedAt())
                .build();
    }
}

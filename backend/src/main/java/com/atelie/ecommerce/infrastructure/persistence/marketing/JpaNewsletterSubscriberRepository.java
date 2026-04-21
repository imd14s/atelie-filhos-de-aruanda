package com.atelie.ecommerce.infrastructure.persistence.marketing;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.NewsletterSubscriberEntity;

@Repository
public interface JpaNewsletterSubscriberRepository extends JpaRepository<NewsletterSubscriberEntity, UUID> {
    Optional<NewsletterSubscriberEntity> findByEmail(String email);
    Optional<NewsletterSubscriberEntity> findByVerificationToken(String token);
    long countByEmailVerifiedTrue();
}

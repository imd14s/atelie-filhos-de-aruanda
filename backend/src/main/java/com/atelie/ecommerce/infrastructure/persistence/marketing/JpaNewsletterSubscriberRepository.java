package com.atelie.ecommerce.infrastructure.persistence.marketing;

import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.NewsletterSubscriberEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface JpaNewsletterSubscriberRepository extends JpaRepository<NewsletterSubscriberEntity, UUID> {
    Optional<NewsletterSubscriberEntity> findByEmail(String email);
    Optional<NewsletterSubscriberEntity> findByVerificationToken(String token);
    long countByEmailVerifiedTrue();
}

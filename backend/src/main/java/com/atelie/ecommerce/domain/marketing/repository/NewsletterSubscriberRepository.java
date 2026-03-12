package com.atelie.ecommerce.domain.marketing.repository;

import com.atelie.ecommerce.domain.marketing.model.NewsletterSubscriber;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.UUID;

public interface NewsletterSubscriberRepository {
    Optional<NewsletterSubscriber> findByEmail(String email);
    Optional<NewsletterSubscriber> findByVerificationToken(String token);
    Page<NewsletterSubscriber> findAll(Pageable pageable);
    boolean existsById(UUID id);
    void deleteById(UUID id);
    NewsletterSubscriber save(NewsletterSubscriber subscriber);
    void deleteAll();
    long count();
}

package com.atelie.ecommerce.domain.marketing.gateway;

import com.atelie.ecommerce.domain.marketing.model.EmailSignature;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface EmailSignatureGateway {
    List<EmailSignature> findAll();
    Page<EmailSignature> findAll(Pageable pageable);
    Optional<EmailSignature> findById(UUID id);
    EmailSignature save(EmailSignature emailSignature);
    void deleteById(UUID id);
}

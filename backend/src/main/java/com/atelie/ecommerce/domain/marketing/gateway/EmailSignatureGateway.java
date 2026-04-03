package com.atelie.ecommerce.domain.marketing.gateway;

import com.atelie.ecommerce.domain.marketing.model.EmailSignature;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmailSignatureGateway {
    List<EmailSignature> findAll();
    Optional<EmailSignature> findById(UUID id);
    EmailSignature save(EmailSignature emailSignature);
    void deleteById(UUID id);
}

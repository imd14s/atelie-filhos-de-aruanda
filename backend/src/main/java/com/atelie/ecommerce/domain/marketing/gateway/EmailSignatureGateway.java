package com.atelie.ecommerce.domain.marketing.gateway;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.domain.marketing.model.EmailSignature;

public interface EmailSignatureGateway {
	List<EmailSignature> findAll();

	Page<EmailSignature> findAll(Pageable pageable);

Optional<EmailSignature> findById(UUID identifier);

EmailSignature saveEntity(EmailSignature emailSignature);

void deleteById(UUID identifier);
}

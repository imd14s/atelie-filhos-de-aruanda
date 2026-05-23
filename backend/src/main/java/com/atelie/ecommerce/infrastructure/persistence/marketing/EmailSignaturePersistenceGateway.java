package com.atelie.ecommerce.infrastructure.persistence.marketing;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.marketing.gateway.EmailSignatureGateway;
import com.atelie.ecommerce.domain.marketing.model.EmailSignature;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailSignatureEntity;
import com.atelie.ecommerce.infrastructure.persistence.marketing.mapper.EmailSignaturePersistenceMapper;

@Component
@RequiredArgsConstructor
public class EmailSignaturePersistenceGateway implements EmailSignatureGateway {

	private final JpaEmailSignatureRepository repository;
	private final EmailSignaturePersistenceMapper mapper;

	@Override
	public List<EmailSignature> findAll() {
		return repository.findAll().stream().map(mapper::toDomain).collect(Collectors.toList());
	}

	@Override
	public Page<EmailSignature> findAll(Pageable pageable) {
		return repository.findAll(pageable).map(mapper::toDomain);
	}

	@Override
	public Optional<EmailSignature> findById(UUID signatureId) {
		return repository.findById(signatureId).map(mapper::toDomain);
	}

    @Override
    public EmailSignature save(EmailSignature emailSignature) {
        EmailSignatureEntity entity = mapper.toEntity(emailSignature);
        if (emailSignature.getId() != null) {
            repository.findById(emailSignature.getId()).ifPresent(existing -> {
                entity.setCreatedAt(existing.getCreatedAt());
            });
        }
        return mapper.toDomain(repository.save(entity));
    }

	@Override
	public void deleteById(UUID signatureId) {
		repository.deleteById(signatureId);
	}
}

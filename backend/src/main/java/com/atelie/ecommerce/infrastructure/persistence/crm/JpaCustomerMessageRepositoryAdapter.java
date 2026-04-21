package com.atelie.ecommerce.infrastructure.persistence.crm;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.crm.model.CustomerMessage;
import com.atelie.ecommerce.domain.crm.repository.CustomerMessageRepository;

@Component
@RequiredArgsConstructor
public class JpaCustomerMessageRepositoryAdapter implements CustomerMessageRepository {

    private final JpaCustomerMessageRepository jpaRepository;

    @Override
    public CustomerMessage save(CustomerMessage message) {
        CustomerMessageEntity entity = toEntity(message);
        CustomerMessageEntity saved = jpaRepository.save(entity);
        return toDomain(saved);
    }

    @Override
    public Optional<CustomerMessage> findById(String id) {
        return jpaRepository.findById(UUID.fromString(id)).map(this::toDomain);
    }

    @Override
    public List<CustomerMessage> findAll() {
        return jpaRepository.findAll().stream().map(this::toDomain).collect(Collectors.toList());
    }

    @Override
    public List<CustomerMessage> findByReplied(boolean replied) {
        return jpaRepository.findByReplied(replied).stream().map(this::toDomain).collect(Collectors.toList());
    }

    private CustomerMessageEntity toEntity(CustomerMessage domain) {
        CustomerMessageEntity entity = new CustomerMessageEntity();
        if (domain.getId() != null) entity.setId(UUID.fromString(domain.getId()));
        entity.setName(domain.getName());
        entity.setEmail(domain.getEmail());
        entity.setSubject(domain.getSubject());
        entity.setMessage(domain.getMessage());
        entity.setReply(domain.getReply());
        entity.setReplied(domain.isReplied());
        entity.setCreatedAt(domain.getCreatedAt());
        entity.setRepliedAt(domain.getRepliedAt());
        return entity;
    }

    private CustomerMessage toDomain(CustomerMessageEntity entity) {
        return CustomerMessage.builder()
                .id(entity.getId().toString())
                .name(entity.getName())
                .email(entity.getEmail())
                .subject(entity.getSubject())
                .message(entity.getMessage())
                .reply(entity.getReply())
                .replied(entity.isReplied())
                .createdAt(entity.getCreatedAt())
                .repliedAt(entity.getRepliedAt())
                .build();
    }
}

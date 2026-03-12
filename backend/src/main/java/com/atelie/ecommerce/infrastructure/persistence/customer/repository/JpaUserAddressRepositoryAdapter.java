package com.atelie.ecommerce.infrastructure.persistence.customer.repository;

import com.atelie.ecommerce.domain.customer.model.UserAddress;
import com.atelie.ecommerce.domain.customer.repository.UserAddressRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.customer.entity.UserAddressEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class JpaUserAddressRepositoryAdapter implements UserAddressRepository {

    private final JpaUserAddressRepository jpaRepository;
    private final JpaUserRepository jpaUserRepository;

    @Override
    public List<UserAddress> findByUserId(UUID userId) {
        return jpaRepository.findByUserId(userId).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<UserAddress> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public List<UserAddress> findByUserIdAndIsDefaultTrue(UUID userId) {
        return jpaRepository.findByUserIdAndIsDefaultTrue(userId).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public UserAddress save(UserAddress address) {
        UserAddressEntity entity = toEntity(address);
        return toDomain(jpaRepository.save(entity));
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    private UserAddress toDomain(UserAddressEntity entity) {
        return UserAddress.builder()
                .id(entity.getId())
                .userId(entity.getUser().getId())
                .label(entity.getLabel())
                .street(entity.getStreet())
                .number(entity.getNumber())
                .complement(entity.getComplement())
                .neighborhood(entity.getNeighborhood())
                .city(entity.getCity())
                .state(entity.getState())
                .zipCode(entity.getZipCode())
                .isDefault(entity.getIsDefault())
                .build();
    }

    private UserAddressEntity toEntity(UserAddress domain) {
        UserEntity user = jpaUserRepository.findById(domain.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + domain.getUserId()));

        return UserAddressEntity.builder()
                .id(domain.getId())
                .user(user)
                .label(domain.getLabel())
                .street(domain.getStreet())
                .number(domain.getNumber())
                .complement(domain.getComplement())
                .neighborhood(domain.getNeighborhood())
                .city(domain.getCity())
                .state(domain.getState())
                .zipCode(domain.getZipCode())
                .isDefault(domain.getIsDefault())
                .build();
    }
}

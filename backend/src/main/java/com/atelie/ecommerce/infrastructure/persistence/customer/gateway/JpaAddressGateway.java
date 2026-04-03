package com.atelie.ecommerce.infrastructure.persistence.customer.gateway;

import com.atelie.ecommerce.domain.customer.gateway.AddressGateway;
import com.atelie.ecommerce.domain.customer.model.UserAddress;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.customer.entity.UserAddressEntity;
import com.atelie.ecommerce.infrastructure.persistence.customer.repository.JpaUserAddressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class JpaAddressGateway implements AddressGateway {

    private final JpaUserAddressRepository addressRepository;
    private final JpaUserRepository userRepository;

    @Override
    public List<UserAddress> findByUserId(UUID userId) {
        return addressRepository.findByUserId(userId).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public Optional<UserAddress> findById(UUID addressId) {
        return addressRepository.findById(addressId).map(this::toDomain);
    }

    @Override
    public UserAddress save(UserAddress address) {
        UserEntity user = userRepository.findById(address.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("Usuário não encontrado: " + address.getUserId()));

        UserAddressEntity entity = UserAddressEntity.builder()
                .id(address.getId())
                .user(user)
                .label(address.getLabel())
                .street(address.getStreet())
                .number(address.getNumber())
                .complement(address.getComplement())
                .neighborhood(address.getNeighborhood())
                .city(address.getCity())
                .state(address.getState())
                .zipCode(address.getZipCode())
                .isDefault(address.getIsDefault())
                .build();

        UserAddressEntity saved = addressRepository.save(entity);
        return toDomain(saved);
    }

    @Override
    public void deleteByUserId(UUID userId) {
        addressRepository.deleteAllByUserId(userId);
    }

    @Override
    public void deleteById(UUID addressId) {
        addressRepository.deleteById(addressId);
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
}

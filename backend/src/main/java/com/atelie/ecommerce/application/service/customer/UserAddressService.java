package com.atelie.ecommerce.application.service.customer;

import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.domain.customer.model.UserAddress;
import com.atelie.ecommerce.infrastructure.persistence.customer.entity.UserAddressEntity;
import com.atelie.ecommerce.infrastructure.persistence.customer.repository.UserAddressRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class UserAddressService {

    private final UserAddressRepository addressRepository;
    private final UserRepository userRepository;

    public UserAddressService(UserAddressRepository addressRepository, UserRepository userRepository) {
        this.addressRepository = addressRepository;
        this.userRepository = userRepository;
    }

    public List<UserAddress> getUserAddresses(UUID userId) {
        return addressRepository.findByUserId(userId).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Transactional
    public UserAddress createAddress(UUID userId, UserAddress address) {
        var user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado"));

        UserAddressEntity entity = new UserAddressEntity();
        entity.setUser(user);
        entity.setLabel(address.getLabel());
        entity.setStreet(address.getStreet());
        entity.setNumber(address.getNumber());
        entity.setComplement(address.getComplement());
        entity.setNeighborhood(address.getNeighborhood());
        entity.setCity(address.getCity());
        entity.setState(address.getState());
        entity.setZipCode(address.getZipCode());
        entity.setIsDefault(address.getIsDefault());

        if (Boolean.TRUE.equals(entity.getIsDefault())) {
            clearDefaults(userId);
        } else if (addressRepository.findByUserId(userId).isEmpty()) {
            entity.setIsDefault(true);
        }

        return toDomain(addressRepository.save(entity));
    }

    @Transactional
    public UserAddress updateAddress(UUID userId, UUID addressId, UserAddress update) {
        UserAddressEntity existing = addressRepository.findById(addressId)
                .orElseThrow(() -> new NotFoundException("Endereço não encontrado"));

        if (!existing.getUser().getId().equals(userId)) {
            throw new IllegalArgumentException("Endereço não pertence a este usuário");
        }

        existing.setLabel(update.getLabel());
        existing.setStreet(update.getStreet());
        existing.setNumber(update.getNumber());
        existing.setComplement(update.getComplement());
        existing.setNeighborhood(update.getNeighborhood());
        existing.setCity(update.getCity());
        existing.setState(update.getState());
        existing.setZipCode(update.getZipCode());

        if (Boolean.TRUE.equals(update.getIsDefault()) && !Boolean.TRUE.equals(existing.getIsDefault())) {
            clearDefaults(userId);
            existing.setIsDefault(true);
        }

        return toDomain(addressRepository.save(existing));
    }

    @Transactional
    public void deleteAddress(UUID userId, UUID addressId) {
        UserAddressEntity existing = addressRepository.findById(addressId)
                .orElseThrow(() -> new NotFoundException("Endereço não encontrado"));

        if (!existing.getUser().getId().equals(userId)) {
            throw new IllegalArgumentException("Endereço não pertence a este usuário");
        }

        addressRepository.delete(existing);

        // Se deletou o padrão, torna o primeiro disponível como padrão
        if (Boolean.TRUE.equals(existing.getIsDefault())) {
            List<UserAddressEntity> remaining = addressRepository.findByUserId(userId);
            if (!remaining.isEmpty()) {
                remaining.get(0).setIsDefault(true);
                addressRepository.save(remaining.get(0));
            }
        }
    }

    private void clearDefaults(UUID userId) {
        List<UserAddressEntity> defaults = addressRepository.findByUserIdAndIsDefaultTrue(userId);
        for (UserAddressEntity addr : defaults) {
            addr.setIsDefault(false);
            addressRepository.save(addr);
        }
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

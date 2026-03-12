package com.atelie.ecommerce.domain.customer.repository;

import com.atelie.ecommerce.domain.customer.model.UserAddress;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserAddressRepository {
    List<UserAddress> findByUserId(UUID userId);
    Optional<UserAddress> findById(UUID id);
    List<UserAddress> findByUserIdAndIsDefaultTrue(UUID userId);
    UserAddress save(UserAddress address);
    void deleteById(UUID id);
}

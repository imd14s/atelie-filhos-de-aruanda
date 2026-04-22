package com.atelie.ecommerce.domain.customer.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.customer.model.UserAddress;

public interface UserAddressRepository {
	List<UserAddress> findByUserId(UUID userId);

	Optional<UserAddress> findById(UUID identifier);

	List<UserAddress> findByUserIdAndIsDefaultTrue(UUID userId);

	UserAddress saveEntity(UserAddress address);

	void deleteById(UUID identifier);
}

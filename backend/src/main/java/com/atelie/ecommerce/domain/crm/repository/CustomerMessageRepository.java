package com.atelie.ecommerce.domain.crm.repository;

import java.util.List;
import java.util.Optional;

import com.atelie.ecommerce.domain.crm.model.CustomerMessage;

public interface CustomerMessageRepository {
	CustomerMessage saveEntity(CustomerMessage message);

	Optional<CustomerMessage> findById(String identifier);

	List<CustomerMessage> findAll();

	List<CustomerMessage> findByReplied(boolean replied);
}

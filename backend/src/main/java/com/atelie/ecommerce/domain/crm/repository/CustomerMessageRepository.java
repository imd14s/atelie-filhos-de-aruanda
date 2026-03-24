package com.atelie.ecommerce.domain.crm.repository;

import com.atelie.ecommerce.domain.crm.model.CustomerMessage;
import java.util.List;
import java.util.Optional;

public interface CustomerMessageRepository {
    CustomerMessage save(CustomerMessage message);
    Optional<CustomerMessage> findById(String id);
    List<CustomerMessage> findAll();
    List<CustomerMessage> findByReplied(boolean replied);
}

package com.atelie.ecommerce.infrastructure.persistence.crm;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.crm.CustomerMessageEntity;

@Repository
public interface JpaCustomerMessageRepository extends JpaRepository<CustomerMessageEntity, UUID> {
    List<CustomerMessageEntity> findByReplied(boolean replied);
}

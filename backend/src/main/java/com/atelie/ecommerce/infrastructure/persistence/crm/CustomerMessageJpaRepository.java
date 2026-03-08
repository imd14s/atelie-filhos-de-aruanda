package com.atelie.ecommerce.infrastructure.persistence.crm;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public interface CustomerMessageJpaRepository extends JpaRepository<CustomerMessageEntity, UUID> {
    List<CustomerMessageEntity> findByReplied(boolean replied);
}

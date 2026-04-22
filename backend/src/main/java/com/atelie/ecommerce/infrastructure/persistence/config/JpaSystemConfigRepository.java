package com.atelie.ecommerce.infrastructure.persistence.config;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
@Repository
public interface JpaSystemConfigRepository extends JpaRepository<SystemConfigEntity, String> {
}

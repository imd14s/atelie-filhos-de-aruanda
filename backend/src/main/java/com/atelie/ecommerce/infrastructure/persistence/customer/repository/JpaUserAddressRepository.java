package com.atelie.ecommerce.infrastructure.persistence.customer.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.customer.entity.UserAddressEntity;

@Repository
public interface JpaUserAddressRepository extends JpaRepository<UserAddressEntity, UUID> {
    @org.springframework.data.jpa.repository.Query("SELECT a FROM UserAddressEntity a WHERE a.user.id = :userId")
    List<UserAddressEntity> findByUserId(@org.springframework.data.repository.query.Param("userId") UUID userId);

    @org.springframework.data.jpa.repository.Query("SELECT a FROM UserAddressEntity a WHERE a.user.id = :userId AND a.isDefault = true")
    List<UserAddressEntity> findByUserIdAndIsDefaultTrue(@org.springframework.data.repository.query.Param("userId") UUID userId);

    @org.springframework.data.jpa.repository.Query("SELECT a FROM UserAddressEntity a WHERE a.user.id = :userId ORDER BY a.isDefault DESC, a.createdAt DESC")
    Optional<UserAddressEntity> findFirstByUserIdOrderByIsDefaultDescCreatedAtDesc(@org.springframework.data.repository.query.Param("userId") UUID userId);

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("DELETE FROM UserAddressEntity a WHERE a.user.id = :userId")
    void deleteAllByUserId(@org.springframework.data.repository.query.Param("userId") UUID userId);

}

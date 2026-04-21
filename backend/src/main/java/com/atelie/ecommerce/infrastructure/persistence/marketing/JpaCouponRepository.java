package com.atelie.ecommerce.infrastructure.persistence.marketing;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.CouponEntity;

@Repository
public interface JpaCouponRepository extends JpaRepository<CouponEntity, UUID> {
    
    @EntityGraph(attributePaths = "validProductIds")
    Optional<CouponEntity> findDistinctByCode(String code);

    default Optional<CouponEntity> findByCode(String code) {
        return findDistinctByCode(code);
    }

    @EntityGraph(attributePaths = "validProductIds")
    List<CouponEntity> findAll(Sort sort);

    @EntityGraph(attributePaths = "validProductIds")
    List<CouponEntity> findDistinctByOwnerIdOrOwnerIdIsNullAndActiveTrue(UUID ownerId);

    @EntityGraph(attributePaths = "validProductIds")
    Page<CouponEntity> findDistinctByOwnerIdOrOwnerIdIsNullAndActiveTrue(UUID ownerId, Pageable pageable);
}

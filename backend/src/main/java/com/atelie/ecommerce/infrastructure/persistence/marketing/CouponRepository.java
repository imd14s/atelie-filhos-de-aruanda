package com.atelie.ecommerce.infrastructure.persistence.marketing;

import com.atelie.ecommerce.domain.marketing.model.Coupon;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CouponRepository extends JpaRepository<Coupon, UUID> {
    @EntityGraph(attributePaths = "validProductIds")
    Optional<Coupon> findDistinctByCode(String code);

    default Optional<Coupon> findByCode(String code) {
        return findDistinctByCode(code);
    }

    @EntityGraph(attributePaths = "validProductIds")
    List<Coupon> findAll(Sort sort);

    @EntityGraph(attributePaths = "validProductIds")
    List<Coupon> findDistinctByOwnerIdOrOwnerIdIsNullAndActiveTrue(UUID ownerId);
}

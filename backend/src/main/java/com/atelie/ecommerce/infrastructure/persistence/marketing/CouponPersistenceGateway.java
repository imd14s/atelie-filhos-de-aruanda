package com.atelie.ecommerce.infrastructure.persistence.marketing;


import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import com.atelie.ecommerce.domain.marketing.gateway.CouponGateway;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.CouponEntity;
import com.atelie.ecommerce.infrastructure.persistence.marketing.mapper.CouponPersistenceMapper;
import lombok.RequiredArgsConstructor;
@Component
@RequiredArgsConstructor
public class CouponPersistenceGateway implements CouponGateway {

    private final JpaCouponRepository repository;
    private final CouponPersistenceMapper mapper;

    @Override
    public org.springframework.data.domain.Page<Coupon> findAll(org.springframework.data.domain.Pageable pageable) {
        return repository.findAll(pageable).map(mapper::toDomain);
    }

    @Override
    public List<Coupon> findAll() {
        return repository.findAll().stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Coupon> findAll(Sort sort) {
        return repository.findAll(sort).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<Coupon> findById(UUID couponId) {
        return repository.findById(couponId).map(mapper::toDomain);
    }

    @Override
    public Optional<Coupon> findByCode(String code) {
        return repository.findByCode(code).map(mapper::toDomain);
    }

    @Override
    public List<Coupon> findMyCoupons(UUID userId) {
        return repository.findDistinctByOwnerIdOrOwnerIdIsNullAndActiveTrue(userId)
                .stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public org.springframework.data.domain.Page<Coupon> findMyCoupons(UUID userId, org.springframework.data.domain.Pageable pageable) {
        return repository.findDistinctByOwnerIdOrOwnerIdIsNullAndActiveTrue(userId, pageable)
                .map(mapper::toDomain);
    }

    @Override
    public Coupon save(Coupon coupon) {
        CouponEntity entity = mapper.toEntity(coupon);
        return mapper.toDomain(repository.save(entity));
    }

    @Override
    public void deleteById(UUID couponId) {
        repository.deleteById(couponId);
    }

    @Override
    public boolean existsById(UUID couponId) {
        return repository.existsById(couponId);
    }

    @Override
    public void deleteAll() {
        repository.deleteAll();
    }
}

package com.atelie.ecommerce.infrastructure.persistence.shipping;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.shipping.gateway.ShippingQuoteCache;
import com.atelie.ecommerce.domain.shipping.model.ShippingOptionVO;
import com.atelie.ecommerce.infrastructure.persistence.shipping.entity.ShippingQuoteEntity;
import com.atelie.ecommerce.infrastructure.persistence.shipping.entity.ShippingQuoteOptionEntity;
import com.atelie.ecommerce.infrastructure.persistence.shipping.repository.ShippingQuoteOptionRepository;
import com.atelie.ecommerce.infrastructure.persistence.shipping.repository.ShippingQuoteRepository;

@Component
public class JpaShippingQuoteGateway implements ShippingQuoteCache {

    private static final Logger log = LoggerFactory.getLogger(JpaShippingQuoteGateway.class);

    private final ShippingQuoteRepository repository;
    private final ShippingQuoteOptionRepository optionRepository;

    private static final long QUOTE_TTL_MINUTES = 15;

    public JpaShippingQuoteGateway(ShippingQuoteRepository repository,
            ShippingQuoteOptionRepository optionRepository) {
        this.repository = repository;
        this.optionRepository = optionRepository;
    }

    @Override
    public UUID save(String zipCode, String itemsHash, boolean eligible, BigDecimal shippingCost,
            List<ShippingOptionVO> options) {
        ShippingQuoteEntity entity = new ShippingQuoteEntity();
        entity.setId(UUID.randomUUID());
        entity.setZipCode(zipCode);
        entity.setItemsHash(itemsHash);
        entity.setEligible(eligible);
        entity.setCreatedAt(OffsetDateTime.now());
        entity.setExpiresAt(OffsetDateTime.now().plusMinutes(QUOTE_TTL_MINUTES));

        repository.save(entity);

        if (options != null) {
            for (ShippingOptionVO option : options) {
                ShippingQuoteOptionEntity optEntity = new ShippingQuoteOptionEntity();
                optEntity.setId(UUID.randomUUID());
                optEntity.setQuoteId(entity.getId());
                optEntity.setOptionName(option.name());
                optEntity.setPrice(option.price());
                optEntity.setDeliveryTime(option.deliveryTime());
                optEntity.setFreeShipping(option.freeShipping());
                optEntity.setProviderCode(option.providerCode());
                optionRepository.save(optEntity);
            }
        }

        log.info("Cotação salva no cache com ID {} (válida até {})", entity.getId(), entity.getExpiresAt());
        return entity.getId();
    }

    @Override
    public Optional<CachedShippingQuote> findById(UUID quoteId) {
        if (quoteId == null) return Optional.empty();

        return repository.findByIdAndNotExpired(quoteId, OffsetDateTime.now())
                .map(entity -> {
                    List<ShippingQuoteOptionEntity> optEntities =
                            optionRepository.findByQuoteIdOrderByPriceAsc(entity.getId());
                    List<ShippingOptionVO> options = optEntities.stream()
                            .map(optionEntity -> new ShippingOptionVO(
                                    null,
                                    optionEntity.getOptionName(),
                                    optionEntity.getPrice(),
                                    optionEntity.getDeliveryTime(),
                                    optionEntity.isFreeShipping(),
                                    optionEntity.getProviderCode()))
                            .toList();
                    BigDecimal shippingCost = options.stream()
                            .map(ShippingOptionVO::price)
                            .filter(java.util.Objects::nonNull)
                            .min(java.math.BigDecimal::compareTo)
                            .orElse(BigDecimal.ZERO);
                    return new CachedShippingQuote(
                            entity.getId(),
                            entity.isEligible(),
                            shippingCost,
                            options);
                });
    }
}

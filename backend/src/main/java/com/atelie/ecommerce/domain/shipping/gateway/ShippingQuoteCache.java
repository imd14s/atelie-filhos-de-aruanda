package com.atelie.ecommerce.domain.shipping.gateway;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.shipping.model.ShippingOptionVO;

public interface ShippingQuoteCache {

    UUID save(String zipCode, String itemsHash, boolean eligible, BigDecimal shippingCost, List<ShippingOptionVO> options);

    Optional<CachedShippingQuote> findById(UUID quoteId);

    record CachedShippingQuote(
        UUID id,
        boolean eligible,
        BigDecimal shippingCost,
        List<ShippingOptionVO> options
    ) {}
}

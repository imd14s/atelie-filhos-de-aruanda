package com.atelie.ecommerce.infrastructure.persistence.shipping;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.shipping.gateway.ShippingQuoteCache;
import com.atelie.ecommerce.domain.shipping.model.ShippingOptionVO;
import com.atelie.ecommerce.infrastructure.persistence.shipping.entity.ShippingQuoteEntity;
import com.atelie.ecommerce.infrastructure.persistence.shipping.repository.ShippingQuoteRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class JpaShippingQuoteGateway implements ShippingQuoteCache {

    private static final Logger log = LoggerFactory.getLogger(JpaShippingQuoteGateway.class);

    private final ShippingQuoteRepository repository;
    private final ObjectMapper objectMapper;

    private static final long QUOTE_TTL_MINUTES = 15;

    public JpaShippingQuoteGateway(ShippingQuoteRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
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

        try {
            entity.setResponse(objectMapper.writeValueAsString(new CachedQuoteData(shippingCost, options)));
        } catch (JsonProcessingException exception) {
            log.error("Falha ao serializar resposta da cotação para cache", exception);
            return null;
        }

        repository.save(entity);
        log.info("Cotação salva no cache com ID {} (válida até {})", entity.getId(), entity.getExpiresAt());
        return entity.getId();
    }

    @Override
    public Optional<CachedShippingQuote> findById(UUID quoteId) {
        if (quoteId == null) return Optional.empty();

        return repository.findByIdAndNotExpired(quoteId, OffsetDateTime.now())
                .map(entity -> {
                    try {
                        CachedQuoteData data = objectMapper.readValue(entity.getResponse(), CachedQuoteData.class);
                        List<ShippingOptionVO> options = data.options() != null ? data.options() : new ArrayList<>();
                        return new CachedShippingQuote(
                                entity.getId(),
                                entity.isEligible(),
                                data.shippingCost() != null ? data.shippingCost() : BigDecimal.ZERO,
                                options);
                    } catch (JsonProcessingException exception) {
                        log.error("Falha ao desserializar cotação em cache {}", quoteId, exception);
                        return null;
                    }
                })
                .filter(quote -> quote != null);
    }

    private record CachedQuoteData(BigDecimal shippingCost, List<ShippingOptionVO> options) {}
}

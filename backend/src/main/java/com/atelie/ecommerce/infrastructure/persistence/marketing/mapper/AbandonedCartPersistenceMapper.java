package com.atelie.ecommerce.infrastructure.persistence.marketing.mapper;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.atelie.ecommerce.domain.marketing.model.AbandonedCartConfig;
import com.atelie.ecommerce.domain.marketing.model.CartMetadata;
import com.atelie.ecommerce.domain.marketing.model.CartTrigger;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.AbandonedCartConfigEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface AbandonedCartPersistenceMapper {
    AbandonedCartConfig toDomain(AbandonedCartConfigEntity entity);
    AbandonedCartConfigEntity toEntity(AbandonedCartConfig domain);

    default List<CartTrigger> mapTriggers(List<Map<String, Object>> triggers) {
        if (triggers == null) return java.util.Collections.emptyList();
        return triggers.stream()
                .map(m -> new CartTrigger(
                        ((Number) m.getOrDefault("delayInMinutes", 0)).intValue(),
                        (String) m.get("templateId"),
                        Boolean.TRUE.equals(m.get("active"))
                ))
                .collect(Collectors.toList());
    }

    default List<Map<String, Object>> unmapTriggers(List<CartTrigger> triggers) {
        if (triggers == null) return java.util.Collections.emptyList();
        return triggers.stream()
                .map(t -> Map.<String, Object>of(
                        "delayInMinutes", t.delayInMinutes(),
                        "templateId", t.templateId() != null ? t.templateId() : "",
                        "active", t.active()
                ))
                .collect(Collectors.toList());
    }

    default CartMetadata mapMetadata(Map<String, Object> metadata) {
        if (metadata == null) return null;
        return new CartMetadata(
                ((Number) metadata.getOrDefault("maxReminders", 0)).intValue(),
                ((Number) metadata.getOrDefault("coolDownDays", 0)).intValue(),
                (String) metadata.get("campaignSource")
        );
    }

    default Map<String, Object> unmapMetadata(CartMetadata metadata) {
        if (metadata == null) return null;
        return Map.of(
                "maxReminders", metadata.maxReminders(),
                "coolDownDays", metadata.coolDownDays(),
                "campaignSource", metadata.campaignSource() != null ? metadata.campaignSource() : ""
        );
    }
}

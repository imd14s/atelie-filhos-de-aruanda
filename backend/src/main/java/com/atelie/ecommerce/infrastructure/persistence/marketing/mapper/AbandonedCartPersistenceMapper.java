package com.atelie.ecommerce.infrastructure.persistence.marketing.mapper;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.atelie.ecommerce.domain.marketing.model.AbandonedCartConfig;
import com.atelie.ecommerce.domain.marketing.model.CartMetadata;
import com.atelie.ecommerce.domain.marketing.model.CartTrigger;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.AbandonedCartConfigEntity;

@Mapper(componentModel = "spring")
public interface AbandonedCartPersistenceMapper {
	// O dominio chama de "id" o que a entidade expoe como "abandonedConfigId".
	@Mapping(target = "id", source = "abandonedConfigId")
	AbandonedCartConfig toDomain(AbandonedCartConfigEntity entity);

	// Id gerado pelo banco (@GeneratedValue) - nao ha origem no dominio.
	@Mapping(target = "abandonedConfigId", ignore = true)
	AbandonedCartConfigEntity toEntity(AbandonedCartConfig domain);

	default List<CartTrigger> mapTriggers(List<Map<String, Object>> triggers) {
		if (triggers == null)
			return java.util.Collections.emptyList();
		return triggers.stream()
				.map(triggerMap -> new CartTrigger(((Number) triggerMap.getOrDefault("delayInMinutes", 0)).intValue(),
						(String) triggerMap.get("templateId"), Boolean.TRUE.equals(triggerMap.get("active"))))
				.collect(Collectors.toList());
	}

	default List<Map<String, Object>> unmapTriggers(List<CartTrigger> triggers) {
		if (triggers == null)
			return java.util.Collections.emptyList();
		return triggers.stream()
				.map(trigger -> Map.<String, Object>of("delayInMinutes", trigger.delayInMinutes(), "templateId",
						trigger.templateId() != null ? trigger.templateId() : "", "active", trigger.active()))
				.collect(Collectors.toList());
	}

	default CartMetadata mapMetadata(Map<String, Object> metadata) {
		if (metadata == null)
			return null;
		return new CartMetadata(((Number) metadata.getOrDefault("maxReminders", 0)).intValue(),
				((Number) metadata.getOrDefault("coolDownDays", 0)).intValue(),
				(String) metadata.get("campaignSource"));
	}

	default Map<String, Object> unmapMetadata(CartMetadata metadata) {
		if (metadata == null)
			return null;
		return Map.of("maxReminders", metadata.maxReminders(), "coolDownDays", metadata.coolDownDays(),
				"campaignSource", metadata.campaignSource() != null ? metadata.campaignSource() : "");
	}
}

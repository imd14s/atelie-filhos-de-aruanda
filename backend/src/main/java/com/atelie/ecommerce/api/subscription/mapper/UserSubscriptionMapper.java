package com.atelie.ecommerce.api.subscription.mapper;

import java.util.Collections;
import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

import com.atelie.ecommerce.application.dto.subscription.UserSubscriptionItemResponse;
import com.atelie.ecommerce.application.dto.subscription.UserSubscriptionResponse;
import com.atelie.ecommerce.domain.subscription.model.Subscription;

/**
 * Mapper for converting Subscription domain model to response DTOs (CP-1.5).
 * Follows Clean Architecture: isolates the API layer from persistence models.
 * Handles null items by returning an empty list instead of null.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE, builder = @org.mapstruct.Builder(disableBuilder = true))
public interface UserSubscriptionMapper {

	/**
	 * Converts a Subscription domain object to a UserSubscriptionResponse DTO.
	 * When items is null, maps to an empty list instead of null.
	 *
	 * @param domain the Subscription domain object to convert
	 * @return the UserSubscriptionResponse DTO, or null if domain is null
	 */
	@Mapping(target = "items", source = "items", qualifiedByName = "mapItemsToEmptyList")
	UserSubscriptionResponse toResponse(Subscription domain);

	/**
	 * Converts a SubscriptionItem domain object to a UserSubscriptionItemResponse DTO.
	 *
	 * @param domain the SubscriptionItem domain object to convert
	 * @return the UserSubscriptionItemResponse DTO, or null if domain is null
	 */
	UserSubscriptionItemResponse toItemResponse(Subscription.SubscriptionItem domain);

	/**
	 * Maps a list of subscription items to response items, returning an empty
	 * list when the source is null instead of propagating null.
	 *
	 * @param items the list of subscription items, may be null
	 * @return the list of item responses, never null
	 */
	@Named("mapItemsToEmptyList")
	default List<UserSubscriptionItemResponse> mapItemsToEmptyList(List<Subscription.SubscriptionItem> items) {
		if (items == null) {
			return Collections.emptyList();
		}
		return items.stream().map(this::toItemResponse).collect(java.util.stream.Collectors.toList());
	}
}

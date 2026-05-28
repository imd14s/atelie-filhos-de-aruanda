package com.atelie.ecommerce.api.catalog.product.mapper;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.application.dto.catalog.product.ProductCreateRequest;
import com.atelie.ecommerce.application.dto.catalog.product.ProductUpdateRequest;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductMedia;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;

@Component
public class ProductRequestMapper {

	public Product toDomain(ProductCreateRequest request) {
		if (request == null)
			return null;

		List<ProductVariant> variants = new ArrayList<>();
		
		if (request.getVariants() != null && !request.getVariants().isEmpty()) {
			variants = mapCreateVariantsToDomain(request.getVariants());
		} else {
			variants.add(ProductVariant.builder()
				.title(request.getTitle())
				.description(request.getDescription())
				.price(request.getPrice() != null ? request.getPrice() : BigDecimal.ZERO)
				.originalPrice(request.getOriginalPrice())
				.stock(0)
				.weight(request.getWeight())
				.height(request.getHeight())
				.width(request.getWidth())
				.length(request.getLength())
				.active(request.getActive() != null ? request.getActive() : true)
				.isMain(true)
				.build());
		}

		return Product.builder()
			.categoryId(request.getCategoryId())
			.active(request.getActive() != null ? request.getActive() : true)
			.parentVariantId(request.getParentVariantId())
			.alertEnabled(request.getAlertEnabled() != null ? request.getAlertEnabled() : false)
			.variants(variants)
			.build();
	}

	public Product toDomain(ProductUpdateRequest request) {
		if (request == null)
			return null;

		List<ProductVariant> variants = new ArrayList<>();
		
		if (request.getVariants() != null && !request.getVariants().isEmpty()) {
			variants = mapUpdateVariantsToDomain(request.getVariants());
		} else {
			variants.add(ProductVariant.builder()
				.title(request.getTitle())
				.description(request.getDescription())
				.price(request.getPrice())
				.originalPrice(request.getOriginalPrice())
				.weight(request.getWeight())
				.height(request.getHeight())
				.width(request.getWidth())
				.length(request.getLength())
				.active(request.getActive())
				.isMain(true)
				.build());
		}

		return Product.builder()
			.categoryId(request.getCategoryId())
			.active(request.getActive() != null ? request.getActive() : true)
			.parentVariantId(request.getParentVariantId())
			.alertEnabled(request.getAlertEnabled() != null ? request.getAlertEnabled() : false)
			.variants(variants)
			.build();
	}

	private List<ProductVariant> mapCreateVariantsToDomain(List<ProductCreateRequest.VariantRequest> variantRequests) {
		if (variantRequests == null)
			return new ArrayList<>();
		return variantRequests.stream()
			.map(variant -> ProductVariant.builder()
				.id(variant.getId())
				.sku(variant.getSku())
				.title(variant.getTitle())
				.description(variant.getDescription())
				.price(variant.getPrice())
				.originalPrice(variant.getOriginalPrice())
				.stock(variant.getStock())
				.weight(variant.getWeight())
				.height(variant.getHeight())
				.width(variant.getWidth())
				.length(variant.getLength())
				.color(variant.getColor())
				.size(variant.getSize())
				.imageUrl(variant.getImageUrl())
				.isMain(variant.getIsMain())
				.media(variant.getMedia() != null
					? variant.getMedia().stream()
						.map(mediaItem -> ProductMedia.builder()
							.url(mediaItem.getUrl())
							.type(mediaItem.getType())
							.isMain(mediaItem.getIsMain())
							.build())
						.collect(Collectors.toList())
					: new ArrayList<>())
				.build())
			.collect(Collectors.toList());
	}

	private List<ProductVariant> mapUpdateVariantsToDomain(List<ProductUpdateRequest.VariantRequest> variantRequests) {
		if (variantRequests == null)
			return new ArrayList<>();
		return variantRequests.stream()
			.map(variant -> ProductVariant.builder()
				.id(variant.getId())
				.sku(variant.getSku())
				.title(variant.getTitle())
				.description(variant.getDescription())
				.price(variant.getPrice())
				.originalPrice(variant.getOriginalPrice())
				.stock(variant.getStock())
				.weight(variant.getWeight())
				.height(variant.getHeight())
				.width(variant.getWidth())
				.length(variant.getLength())
				.color(variant.getColor())
				.size(variant.getSize())
				.imageUrl(variant.getImageUrl())
				.isMain(variant.getIsMain())
				.media(variant.getMedia() != null
					? variant.getMedia().stream()
						.map(mediaItem -> ProductMedia.builder()
							.url(mediaItem.getUrl())
							.type(mediaItem.getType())
							.isMain(mediaItem.getIsMain())
							.build())
						.collect(Collectors.toList())
					: new ArrayList<>())
				.build())
			.collect(Collectors.toList());
	}
}
package com.atelie.ecommerce.api.catalog.product.mapper;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.application.dto.catalog.product.ProductMediaResponse;
import com.atelie.ecommerce.application.dto.catalog.product.ProductResponse;
import com.atelie.ecommerce.application.dto.catalog.product.ProductVariantResponse;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.infrastructure.persistence.media.JpaMediaAssetRepository;

@Component
public class ProductResponseMapper {

	private final JpaMediaAssetRepository mediaAssetRepository;

	public ProductResponseMapper(JpaMediaAssetRepository mediaAssetRepository) {
		this.mediaAssetRepository = mediaAssetRepository;
	}

	/**
	 * Resolve o id do media_asset a partir da URL (storageKey). O front usa esse id
	 * em DELETE /media/{id} e PATCH /media/{id}/cover. Retorna null para URLs sem
	 * registro em media_assets (ex.: mídia legada) — nesse caso o front apenas não
	 * oferece deleção granular daquele item.
	 */
	private String resolveMediaId(String url) {
		if (url == null) {
			return null;
		}
		return mediaAssetRepository.findByStorageKey(url)
				.map(asset -> String.valueOf(asset.getId()))
				.orElse(null);
	}

	public ProductResponse toResponse(Product product) {
		if (product == null)
			return null;
		List<String> images = product.getImages() != null ? new ArrayList<>(product.getImages()) : new ArrayList<>();

		Integer stock = product.getStock();
		if (stock == null && product.getVariants() != null && !product.getVariants().isEmpty()) {
			stock = product.getVariants().stream()
					.filter(variant -> variant.getStock() != null)
					.mapToInt(ProductVariant::getStock)
					.sum();
		}

		String effectiveImageUrl = null;
		if (product.getVariants() != null && !product.getVariants().isEmpty()) {
			effectiveImageUrl = product.getVariants().stream()
					.filter(variant -> variant.getImageUrl() != null && !variant.getImageUrl().isEmpty())
					.findFirst()
					.map(ProductVariant::getImageUrl)
					.orElse(null);
		}
		if (effectiveImageUrl == null && product.getMedia() != null && !product.getMedia().isEmpty()) {
			effectiveImageUrl = product.getMedia().stream()
					.filter(mediaItem -> mediaItem.isMain())
					.findFirst()
					.map(com.atelie.ecommerce.domain.catalog.model.ProductMedia::getUrl)
					.orElse(null);
		}

		List<ProductMediaResponse> mediaResponses = product.getMedia() != null && !product.getMedia().isEmpty()
				? mapDomainMediaToResponse(product.getMedia())
				: buildMediaResponse(product.getImageUrl(), images);

		return ProductResponse.builder().productId(product.getId()).title(product.getTitle())
				.description(product.getDescription()).price(product.getPrice())
				.originalPrice(product.getOriginalPrice()).stock(stock).weight(product.getWeight())
				.height(product.getHeight()).width(product.getWidth()).length(product.getLength())
				.imageUrl(effectiveImageUrl).discountPercentage(product.getDiscountPercentage())
				.categoryId(product.getCategoryId()).images(images).media(mediaResponses)
				.variants(product.getVariants() != null
						? product.getVariants().stream().map(this::toVariantResponse).collect(Collectors.toList())
						: null)
				.active(product.getActive()).alertEnabled(product.getAlertEnabled()).createdAt(product.getCreatedAt())
				.updatedAt(product.getUpdatedAt()).parentVariantId(product.getParentVariantId()).build();
	}

	public ProductVariantResponse toVariantResponse(ProductVariant variant) {
		if (variant == null)
			return null;
		List<String> images = variant.getImages() != null ? new ArrayList<>(variant.getImages()) : new ArrayList<>();

		List<ProductMediaResponse> mediaResponses = variant.getMedia() != null && !variant.getMedia().isEmpty()
				? mapDomainMediaToResponse(variant.getMedia())
				: buildMediaResponse(variant.getImageUrl(), images);

		return ProductVariantResponse.builder().variantId(variant.getId()).productId(variant.getProductId())
				.skuCode(variant.getSku()).gtin(variant.getGtin()).slug(variant.getSlug())
				.title(variant.getTitle()).description(variant.getDescription()).price(variant.getPrice())
				.originalPrice(variant.getOriginalPrice()).stock(variant.getStock()).weight(variant.getWeight())
				.height(variant.getHeight()).width(variant.getWidth()).length(variant.getLength())
				.color(variant.getColor()).size(variant.getSize()).imageUrl(variant.getImageUrl()).images(images)
				.media(mediaResponses).active(variant.getActive()).isMain(variant.getIsMain())
				.createdAt(variant.getCreatedAt()).updatedAt(variant.getUpdatedAt()).build();
	}

	private List<ProductMediaResponse> mapDomainMediaToResponse(
			List<com.atelie.ecommerce.domain.catalog.model.ProductMedia> mediaList) {
		if (mediaList == null)
			return new ArrayList<>();
        return mediaList.stream().map(
            mediaItem -> ProductMediaResponse.builder().id(resolveMediaId(mediaItem.getUrl())).mediaUrl(mediaItem.getUrl()).type(mediaItem.getType()).isMain(mediaItem.isMain()).build())
				.collect(Collectors.toList());
	}

	private List<ProductMediaResponse> buildMediaResponse(String mainImageUrl, List<String> images) {
		if (images == null)
			return new ArrayList<>();
		return images.stream().filter(java.util.Objects::nonNull).map(mediaUrl -> {
			String type = "IMAGE";
			String lower = mediaUrl.toLowerCase();
			if (lower.endsWith(".mp4") || lower.endsWith(".webm") || lower.endsWith(".mov")) {
				type = "VIDEO";
			}
			return ProductMediaResponse.builder().id(resolveMediaId(mediaUrl)).mediaUrl(mediaUrl).type(type)
					.isMain(mediaUrl.equals(mainImageUrl)).build();
		}).collect(Collectors.toList());
	}
}

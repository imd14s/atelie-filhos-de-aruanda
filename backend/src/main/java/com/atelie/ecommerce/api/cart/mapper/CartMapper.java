package com.atelie.ecommerce.api.cart.mapper;

import java.util.Collections;
import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import com.atelie.ecommerce.application.dto.cart.CartItemResponseDTO;
import com.atelie.ecommerce.application.dto.cart.CartResponseDTO;
import com.atelie.ecommerce.domain.cart.model.Cart;
import com.atelie.ecommerce.domain.cart.model.CartItem;

/**
 * Mapper para conversão entre o modelo de Domínio Cart entity os DTOs de
 * Resposta da API. No Ateliê Filhos de Aruanda, a API é desacoplada da
 * persistência, consumindo apenas objetos de domínio.
 */
@Mapper(componentModel = "spring")
public interface CartMapper {

	@Mapping(target = "id", source = "cartId")
	CartResponseDTO toResponse(Cart domain);

	@Mapping(target = "id", source = "productId")
	@Mapping(target = "variantId", expression = "java(domain.getVariantId() != null ? domain.getVariantId().toString() : \"\")")
	@Mapping(target = "slug", source = "slug")
	@Mapping(target = "name", source = "productName")
	@Mapping(target = "price", source = "price")
	@Mapping(target = "quantity", source = "quantity")
	@Mapping(target = "images", source = "imageUrl", qualifiedByName = "mapImagesFromUrl")
	CartItemResponseDTO toItemResponse(CartItem domain);

	@Named("mapImagesFromUrl")
	default List<String> mapImagesFromUrl(String imageUrl) {
		if (imageUrl == null || imageUrl.isBlank()) {
			return Collections.emptyList();
		}
		return List.of(imageUrl);
	}
}

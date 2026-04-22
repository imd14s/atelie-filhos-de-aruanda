package com.atelie.ecommerce.api.order.mapper;

import java.math.BigDecimal;
import java.util.UUID;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import com.atelie.ecommerce.application.dto.order.OrderItemResponse;
import com.atelie.ecommerce.application.dto.order.OrderResponse;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderItem;

/**
 * Mapper para conversão entre o modelo de Domínio Order entity os DTOs de Resposta da API.
 * Centraliza a lógica de formatação de endereços entity transformação de URLs para o Frontend.
 */
@Mapper(componentModel = "spring")
public interface OrderMapper {
 
    @Mapping(target = "id", source = "domain", qualifiedByName = "mapOrderId")
    @Mapping(target = "shippingAddress", source = "domain", qualifiedByName = "formatAddress")
    @Mapping(target = "paymentStatus", ignore = true)
    OrderResponse toResponse(Order domain);
 
    @Mapping(target = "productId", source = "productId", qualifiedByName = "toUuid")
    @Mapping(target = "variantId", source = "productVariantId", qualifiedByName = "toUuid")
    @Mapping(target = "productImage", source = "productImage", qualifiedByName = "formatImageUrl")
    @Mapping(target = "unitPrice", source = "price")
    @Mapping(target = "totalPrice", expression = "java(calculateTotalPrice(domain))")
    OrderItemResponse toItemResponse(OrderItem domain);
 
    @Named("mapOrderId")
    default UUID mapOrderId(Order domain) {
        if (domain.getId() == null || domain.getId().isBlank()) {
            return UUID.randomUUID();
        }
        try {
            return UUID.fromString(domain.getId());
        } catch (Exception entity) {
            return UUID.randomUUID();
        }
    }
 
    @Named("formatAddress")
    default String formatAddress(Order order) {
        if (order.getShippingStreet() == null) return null;
        return String.format("%s, %s%s - %s, %s - %s, %s",
                order.getShippingStreet(),
                order.getShippingNumber(),
                order.getShippingComplement() != null && !order.getShippingComplement().isEmpty()
                        ? " (" + order.getShippingComplement() + ")"
                        : "",
                order.getShippingNeighborhood(),
                order.getShippingCity(),
                order.getShippingState(),
                order.getShippingZipCode());
    }
 
    @Named("toUuid")
    default UUID toUuid(String val) {
        if (val == null || val.isBlank()) return null;
        try {
            return UUID.fromString(val);
        } catch (Exception entity) {
            return null;
        }
    }
 
    @Named("formatImageUrl")
    default String formatImageUrl(String imageUrl) {
        if (imageUrl == null || imageUrl.isEmpty()) {
            return "/images/default.png";
        }
        if (!imageUrl.startsWith("http") && !imageUrl.startsWith("/") && !imageUrl.equals("/images/default.png")) {
            return "/local-media/" + imageUrl;
        }
        return imageUrl;
    }
 
    default BigDecimal calculateTotalPrice(OrderItem domain) {
        BigDecimal unitPrice = domain.getPrice();
        return (unitPrice != null && domain.getQuantity() != null)
                ? unitPrice.multiply(BigDecimal.valueOf(domain.getQuantity()))
                : BigDecimal.ZERO;
    }
}

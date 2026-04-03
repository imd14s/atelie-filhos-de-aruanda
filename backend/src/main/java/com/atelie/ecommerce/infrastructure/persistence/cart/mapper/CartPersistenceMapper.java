package com.atelie.ecommerce.infrastructure.persistence.cart.mapper;

import com.atelie.ecommerce.domain.cart.model.Cart;
import com.atelie.ecommerce.domain.cart.model.CartItem;
import com.atelie.ecommerce.infrastructure.persistence.cart.CartEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.CartItemEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.List;

/**
 * Mapper para conversão entre a camada de Persistência (Entity) e a camada de Domínio (Model).
 * No Ateliê Filhos de Aruanda, este mapper é essencial para garantir que a lógica de aplicação
 * não seja poluída por detalhes de infraestrutura do Hibernate/JPA.
 */
@Mapper(componentModel = "spring")
public interface CartPersistenceMapper {

    @Mapping(target = "userId", source = "user.id")
    Cart toDomain(CartEntity entity);

    @Mapping(target = "cartId", source = "cart.id")
    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "variantId", source = "variant.id")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "price", source = "product.price")
    @Mapping(target = "imageUrl", source = "entity", qualifiedByName = "mapBestImageUrl")
    CartItem toDomainItem(CartItemEntity entity);

    List<CartItem> toDomainItems(List<CartItemEntity> entities);

    @Mapping(target = "user", ignore = true)
    @Mapping(target = "items", ignore = true)
    CartEntity toEntity(Cart domain);

    @Named("mapBestImageUrl")
    default String mapBestImageUrl(CartItemEntity item) {
        if (item == null) return null;
        
        // 1. Tentar pegar a imagem da variante
        ProductVariantEntity variant = item.getVariant();
        if (variant != null && variant.getImages() != null && !variant.getImages().isEmpty()) {
            return variant.getImages().iterator().next();
        }
        
        // 2. Se a variante não tiver imagem específica, tentar a imagem principal da variante (legado)
        if (variant != null && variant.getImageUrl() != null) {
            return variant.getImageUrl();
        }

        // 3. Fallback para a imagem principal do produto
        ProductEntity product = item.getProduct();
        if (product != null && product.getImageUrl() != null) {
            return product.getImageUrl();
        }

        return null;
    }
}

package com.atelie.ecommerce.application.service.cart;

import com.atelie.ecommerce.api.common.exception.BusinessException;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.CartEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.CartItemEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.JpaCartItemRepository;
import com.atelie.ecommerce.infrastructure.persistence.cart.JpaCartRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private JpaCartRepository cartRepository;
    @Mock
    private JpaCartItemRepository cartItemRepository;
    @Mock
    private JpaProductRepository productRepository;
    @Mock
    private JpaProductVariantRepository variantRepository;
    @Mock
    private JpaUserRepository userRepository;
    @Mock
    private com.atelie.ecommerce.application.service.analytics.AnalyticsService analyticsService;

    @InjectMocks
    private CartService cartService;

    private UUID userId;
    private UserEntity user;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        user = UserEntity.builder().id(userId).build();
    }

    @Test
    void getCartByUserId_ShouldReturnExistingCart() {
        CartEntity cart = new CartEntity();
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));

        CartEntity result = cartService.getCartByUserId(userId);

        assertEquals(cart, result);
        verify(cartRepository, never()).save(any());
    }

    @Test
    void getCartByUserId_ShouldCreateNewCartIfNotFound() {
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(cartRepository.save(any(CartEntity.class))).thenAnswer(i -> i.getArguments()[0]);

        CartEntity result = cartService.getCartByUserId(userId);

        assertNotNull(result);
        assertEquals(user, result.getUser());
        verify(cartRepository).save(any(CartEntity.class));
    }

    @Test
    void getCartByUserId_ShouldThrowExceptionIfUserNotFound() {
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> cartService.getCartByUserId(userId));
    }

    @Test
    void syncCart_ShouldSyncItemsSuccessfully() {
        CartEntity cart = CartEntity.builder().items(new ArrayList<>()).build();
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        
        UUID productId = UUID.randomUUID();
        ProductEntity product = new ProductEntity(productId, null, true);
        product.setName("Prod");
        product.setDescription("Desc");
        product.setPrice(BigDecimal.TEN);
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        
        UUID variantId = UUID.randomUUID();
        ProductVariantEntity variant = new ProductVariantEntity();
        variant.setId(variantId);
        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));

        List<Map<String, Object>> itemsData = List.of(
            Map.of("id", productId.toString(), "variantId", variantId.toString(), "quantity", 2)
        );

        when(cartRepository.save(any(CartEntity.class))).thenAnswer(i -> i.getArguments()[0]);

        CartEntity result = cartService.syncCart(userId, itemsData);

        assertEquals(1, result.getItems().size());
        assertEquals(productId, result.getItems().get(0).getProduct().getId());
        assertEquals(variantId, result.getItems().get(0).getVariant().getId());
        assertEquals(2, result.getItems().get(0).getQuantity());
        verify(cartRepository).save(cart);
    }

    @Test
    void syncCart_ShouldClearExistingItemsBeforeSyncing() {
        // Carrinho já com 1 item
        CartItemEntity existingItem = new CartItemEntity();
        existingItem.setQuantity(5);
        CartEntity cart = CartEntity.builder()
                .items(new ArrayList<>(List.of(existingItem)))
                .build();
        
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        
        UUID newProductId = UUID.randomUUID();
        ProductEntity newProduct = new ProductEntity(newProductId, null, true);
        newProduct.setName("New Prod");
        newProduct.setPrice(BigDecimal.TEN);
        when(productRepository.findById(newProductId)).thenReturn(Optional.of(newProduct));
        
        List<Map<String, Object>> itemsData = List.of(
            Map.of("id", newProductId.toString(), "quantity", 1)
        );

        when(cartRepository.save(any(CartEntity.class))).thenAnswer(i -> i.getArguments()[0]);

        CartEntity result = cartService.syncCart(userId, itemsData);

        // Deve ter APENAS o novo item (o antigo deve ter sido removido pelo clear())
        assertEquals(1, result.getItems().size());
        assertEquals(newProductId, result.getItems().get(0).getProduct().getId());
        assertEquals(1, result.getItems().get(0).getQuantity());
    }

    @Test
    void syncCart_ShouldHandleItemsWithoutVariant() {
        CartEntity cart = CartEntity.builder().items(new ArrayList<>()).build();
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        
        UUID productId = UUID.randomUUID();
        ProductEntity product = new ProductEntity(productId, null, true);
        product.setName("Prod");
        product.setDescription("Desc");
        product.setPrice(BigDecimal.TEN);
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        List<Map<String, Object>> itemsData = List.of(
            new HashMap<String, Object>() {{
                put("id", productId.toString());
                put("quantity", 1);
                put("variantId", null);
            }}
        );

        when(cartRepository.save(any(CartEntity.class))).thenAnswer(i -> i.getArguments()[0]);

        CartEntity result = cartService.syncCart(userId, itemsData);

        assertNull(result.getItems().get(0).getVariant());
        assertEquals(1, result.getItems().size());
    }

    @Test
    void syncCart_ShouldThrowIfProductNotFound() {
        CartEntity cart = CartEntity.builder().items(new ArrayList<>()).build();
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        
        UUID productId = UUID.randomUUID();
        when(productRepository.findById(productId)).thenReturn(Optional.empty());

        List<Map<String, Object>> itemsData = List.of(
            Map.of("id", productId.toString(), "quantity", 1)
        );

        assertThrows(BusinessException.class, () -> cartService.syncCart(userId, itemsData));
    }

    @Test
    void clearCart_ShouldClearItemsIfCartExists() {
        CartEntity cart = new CartEntity();
        cart.setItems(new ArrayList<>(List.of(new CartItemEntity())));
        
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));

        cartService.clearCart(userId);

        assertTrue(cart.getItems().isEmpty());
        verify(cartRepository).save(cart);
    }

    @Test
    void clearCart_ShouldDoNothingIfCartNotFound() {
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.empty());

        cartService.clearCart(userId);

        verify(cartRepository, never()).save(any());
    }
}

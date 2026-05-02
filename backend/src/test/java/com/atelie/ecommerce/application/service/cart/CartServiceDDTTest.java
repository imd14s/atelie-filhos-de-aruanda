package com.atelie.ecommerce.application.service.cart;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.cart.dto.CartSyncRequest;
import com.atelie.ecommerce.domain.cart.dto.CartSyncRequest.CartItem;
import com.atelie.ecommerce.domain.cart.gateway.CartGateway;
import com.atelie.ecommerce.domain.cart.model.Cart;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.gateway.ProductVariantGateway;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.exception.BusinessException;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("[DDT] CartService - Data-Driven Tests")
class CartServiceDDTTest {

    @Mock
    private CartGateway cartGateway;

    @Mock
    private ProductGateway productGateway;

    @Mock
    private ProductVariantGateway variantGateway;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CartService cartService;

    private UUID userId;
    private UUID productId;
    private UUID variantId;
    private User testUser;
    private Product testProduct;
    private ProductVariant testVariant;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        productId = UUID.randomUUID();
        variantId = UUID.randomUUID();

        testUser = new User();
        testUser.setId(userId);
        testUser.setEmail("test@example.com");
        testUser.setTitle("Test User");

        testProduct = new Product();
        testProduct.setId(productId);
        testProduct.setTitle("Test Product");
        testProduct.setActive(true);

        testVariant = new ProductVariant();
        testVariant.setId(variantId);
        testVariant.setProductId(productId);
        testVariant.setTitle("Test Variant");
        testVariant.setPrice(new BigDecimal("99.90"));
        testVariant.setIsMain(true);
        testVariant.setActive(true);

        List<ProductVariant> variants = new ArrayList<>();
        variants.add(testVariant);
        testProduct.setVariants(variants);

        // Default mocks
        lenient().when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        lenient().when(productGateway.findById(productId)).thenReturn(Optional.of(testProduct));
        lenient().when(cartGateway.findByUserId(userId)).thenReturn(Optional.empty());
    }

    @Test
    @DisplayName("[CF] Sync cart with valid single item should succeed")
    void syncCart_ValidSingleItem_ShouldSucceed() {
        CartSyncRequest.CartItem item = new CartSyncRequest.CartItem(productId, variantId, 2);
        CartSyncRequest request = new CartSyncRequest(userId, List.of(item));

        when(cartGateway.findByUserId(userId)).thenReturn(Optional.empty());
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(productGateway.findById(productId)).thenReturn(Optional.of(testProduct));
        when(variantGateway.findById(variantId)).thenReturn(Optional.of(testVariant));
        when(cartGateway.save(any(Cart.class))).thenAnswer(invocation -> {
            Cart cart = invocation.getArgument(0);
            cart.setCartId(UUID.randomUUID());
            cart.setCreatedAt(LocalDateTime.now());
            cart.setUpdatedAt(LocalDateTime.now());
            return cart;
        });

        Cart result = cartService.syncCart(request);

        assertNotNull(result);
        assertEquals(1, result.getItems().size());
        assertEquals(productId, result.getItems().get(0).getProductId());
        assertEquals(2, result.getItems().get(0).getQuantity());
        verify(cartGateway).save(any(Cart.class));
    }

    @Test
    @DisplayName("[CF] Sync cart with null quantity should default to 1")
    void syncCart_NullQuantity_ShouldDefaultToOne() {
        CartSyncRequest.CartItem item = new CartSyncRequest.CartItem(productId, variantId, null);
        CartSyncRequest request = new CartSyncRequest(userId, List.of(item));

        when(cartGateway.findByUserId(userId)).thenReturn(Optional.empty());
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(productGateway.findById(productId)).thenReturn(Optional.of(testProduct));
        when(variantGateway.findById(variantId)).thenReturn(Optional.of(testVariant));
        when(cartGateway.save(any(Cart.class))).thenAnswer(invocation -> {
            Cart cart = invocation.getArgument(0);
            cart.setCartId(UUID.randomUUID());
            cart.setCreatedAt(LocalDateTime.now());
            cart.setUpdatedAt(LocalDateTime.now());
            return cart;
        });

        Cart result = cartService.syncCart(request);

        assertNotNull(result);
        assertEquals(1, result.getItems().get(0).getQuantity());
    }

    @Test
    @DisplayName("[CF] Get cart by user ID should return existing cart")
    void getCartByUserId_ExistingCart_ShouldReturnCart() {
        Cart existingCart = Cart.builder()
                .cartId(UUID.randomUUID())
                .userId(userId)
                .items(new ArrayList<>())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        when(cartGateway.findByUserId(userId)).thenReturn(Optional.of(existingCart));

        Cart result = cartService.getCartByUserId(userId);

        assertNotNull(result);
        assertEquals(userId, result.getUserId());
    }

    @Test
    @DisplayName("[CF] Get cart by user ID should create new cart when not exists")
    void getCartByUserId_NonExistingCart_ShouldCreateNewCart() {
        when(cartGateway.findByUserId(userId)).thenReturn(Optional.empty());
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(cartGateway.save(any(Cart.class))).thenAnswer(invocation -> {
            Cart cart = invocation.getArgument(0);
            cart.setCartId(UUID.randomUUID());
            cart.setCreatedAt(LocalDateTime.now());
            cart.setUpdatedAt(LocalDateTime.now());
            return cart;
        });

        Cart result = cartService.getCartByUserId(userId);

        assertNotNull(result);
        assertEquals(userId, result.getUserId());
        verify(cartGateway).save(any(Cart.class));
    }

    @Test
    @DisplayName("[CF] Clear cart should remove all items")
    void clearCart_ExistingCart_ShouldRemoveItems() {
        Cart cart = Cart.builder()
                .cartId(UUID.randomUUID())
                .userId(userId)
                .items(new ArrayList<>())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        when(cartGateway.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartGateway.save(any(Cart.class))).thenReturn(cart);

        cartService.clearCart(userId);

        assertTrue(cart.getItems().isEmpty());
        verify(cartGateway).save(cart);
    }

    @Test
    @DisplayName("[CF] Clear cart with non-existing cart should not throw")
    void clearCart_NonExistingCart_ShouldNotThrow() {
        when(cartGateway.findByUserId(userId)).thenReturn(Optional.empty());

        assertDoesNotThrow(() -> cartService.clearCart(userId));
        verify(cartGateway, never()).save(any(Cart.class));
    }

    @Test
    @DisplayName("[BC] Cart with 50 items should succeed")
    void syncCart_FiftyItems_ShouldSucceed() {
        List<CartItem> items = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            UUID prodId = UUID.randomUUID();
            Product product = new Product();
            product.setId(prodId);
            product.setTitle("Product " + i);
            product.setActive(true);

            ProductVariant variant = new ProductVariant();
            variant.setId(UUID.randomUUID());
            variant.setProductId(prodId);
            variant.setTitle("Variant " + i);
            variant.setPrice(new BigDecimal("10.00"));
            variant.setIsMain(true);
            variant.setActive(true);

            List<ProductVariant> variants = new ArrayList<>();
            variants.add(variant);
            product.setVariants(variants);

            when(productGateway.findById(prodId)).thenReturn(Optional.of(product));
            when(variantGateway.findById(variant.getId())).thenReturn(Optional.of(variant));

            items.add(new CartItem(prodId, variant.getId(), 1));
        }

        CartSyncRequest request = new CartSyncRequest(userId, items);

        when(cartGateway.findByUserId(userId)).thenReturn(Optional.empty());
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(cartGateway.save(any(Cart.class))).thenAnswer(invocation -> {
            Cart cart = invocation.getArgument(0);
            cart.setCartId(UUID.randomUUID());
            cart.setCreatedAt(LocalDateTime.now());
            cart.setUpdatedAt(LocalDateTime.now());
            return cart;
        });

        Cart result = cartService.syncCart(request);

        assertNotNull(result);
        assertEquals(50, result.getItems().size());
    }

    @Test
    @DisplayName("[BC] Cart with quantity at maximum (99) should succeed")
    void syncCart_QuantityAtMaximum_ShouldSucceed() {
        CartSyncRequest.CartItem item = new CartSyncRequest.CartItem(productId, variantId, 99);
        CartSyncRequest request = new CartSyncRequest(userId, List.of(item));

        when(cartGateway.findByUserId(userId)).thenReturn(Optional.empty());
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(productGateway.findById(productId)).thenReturn(Optional.of(testProduct));
        when(variantGateway.findById(variantId)).thenReturn(Optional.of(testVariant));
        when(cartGateway.save(any(Cart.class))).thenAnswer(invocation -> {
            Cart cart = invocation.getArgument(0);
            cart.setCartId(UUID.randomUUID());
            cart.setCreatedAt(LocalDateTime.now());
            cart.setUpdatedAt(LocalDateTime.now());
            return cart;
        });

        Cart result = cartService.syncCart(request);

        assertNotNull(result);
        assertEquals(99, result.getItems().get(0).getQuantity());
    }

@Test
@DisplayName("[BC] Quantity exceeding maximum (99) should throw BusinessException")
void syncCart_QuantityExceedsMaximum_ShouldThrowException() {
CartSyncRequest.CartItem item = new CartSyncRequest.CartItem(productId, variantId, 100);
CartSyncRequest request = new CartSyncRequest(userId, List.of(item));

when(cartGateway.findByUserId(userId)).thenReturn(Optional.empty());
when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

BusinessException exception = assertThrows(BusinessException.class, () -> {
cartService.syncCart(request);
});

assertTrue(exception.getMessage().contains("máxima") || exception.getMessage().contains("99"));
}

@Test
@DisplayName("[BC] Quantity below minimum (0) should throw BusinessException")
void syncCart_QuantityBelowMinimum_ShouldThrowException() {
CartSyncRequest.CartItem item = new CartSyncRequest.CartItem(productId, variantId, 0);
CartSyncRequest request = new CartSyncRequest(userId, List.of(item));

when(cartGateway.findByUserId(userId)).thenReturn(Optional.empty());
when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

BusinessException exception = assertThrows(BusinessException.class, () -> {
cartService.syncCart(request);
});

assertTrue(exception.getMessage().contains("inválida") || exception.getMessage().contains("zero"));
}

@Test
@DisplayName("[BC] Quantity with negative value should throw BusinessException")
void syncCart_NegativeQuantity_ShouldThrowException() {
CartSyncRequest.CartItem item = new CartSyncRequest.CartItem(productId, variantId, -5);
CartSyncRequest request = new CartSyncRequest(userId, List.of(item));

when(cartGateway.findByUserId(userId)).thenReturn(Optional.empty());
when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

BusinessException exception = assertThrows(BusinessException.class, () -> {
cartService.syncCart(request);
});

assertTrue(exception.getMessage().contains("inválida") || exception.getMessage().contains("zero"));
}

@Test
@DisplayName("[FE] Product not found should throw BusinessException")
void syncCart_ProductNotFound_ShouldThrowException() {
UUID nonExistentProductId = UUID.randomUUID();
CartSyncRequest.CartItem item = new CartSyncRequest.CartItem(nonExistentProductId, null, 1);
CartSyncRequest request = new CartSyncRequest(userId, List.of(item));

when(cartGateway.findByUserId(userId)).thenReturn(Optional.empty());
when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
when(productGateway.findById(nonExistentProductId)).thenReturn(Optional.empty());

BusinessException exception = assertThrows(BusinessException.class, () -> {
cartService.syncCart(request);
});

assertTrue(exception.getMessage().contains("não encontrado") || exception.getMessage().contains("Produto"));
}

@Test
@DisplayName("[FE] Variant not found should throw BusinessException")
void syncCart_VariantNotFound_ShouldThrowException() {
UUID nonExistentVariantId = UUID.randomUUID();
CartSyncRequest.CartItem item = new CartSyncRequest.CartItem(productId, nonExistentVariantId, 1);
CartSyncRequest request = new CartSyncRequest(userId, List.of(item));

when(cartGateway.findByUserId(userId)).thenReturn(Optional.empty());
when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
when(productGateway.findById(productId)).thenReturn(Optional.of(testProduct));
when(variantGateway.findById(nonExistentVariantId)).thenReturn(Optional.empty());

BusinessException exception = assertThrows(BusinessException.class, () -> {
cartService.syncCart(request);
});

assertTrue(exception.getMessage().contains("não encontrada") || exception.getMessage().contains("Variante"));
}

    @Test
    @DisplayName("[FE] User not found when creating cart should throw BusinessException")
    void getCartByUserId_UserNotFound_ShouldThrowException() {
        when(cartGateway.findByUserId(userId)).thenReturn(Optional.empty());
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        BusinessException exception = assertThrows(BusinessException.class, () -> {
            cartService.getCartByUserId(userId);
        });

        assertTrue(exception.getMessage().contains("Usuário inexistente"));
    }

    @Test
    @DisplayName("[FE] Sync cart with null variantId should use main variant")
    void syncCart_NullVariantId_ShouldUseMainVariant() {
        CartSyncRequest.CartItem item = new CartSyncRequest.CartItem(productId, null, 1);
        CartSyncRequest request = new CartSyncRequest(userId, List.of(item));

        when(cartGateway.findByUserId(userId)).thenReturn(Optional.empty());
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(productGateway.findById(productId)).thenReturn(Optional.of(testProduct));
        when(variantGateway.findById(any())).thenReturn(Optional.empty());
        when(cartGateway.save(any(Cart.class))).thenAnswer(invocation -> {
            Cart cart = invocation.getArgument(0);
            cart.setCartId(UUID.randomUUID());
            cart.setCreatedAt(LocalDateTime.now());
            cart.setUpdatedAt(LocalDateTime.now());
            return cart;
        });

        Cart result = cartService.syncCart(request);

        assertNotNull(result);
        assertEquals(1, result.getItems().size());
        assertEquals(variantId, result.getItems().get(0).getVariantId());
    }

    @Test
    @DisplayName("[FE] Sync cart with empty items list should succeed with empty cart")
    void syncCart_EmptyItemsList_ShouldSucceed() {
        CartSyncRequest request = new CartSyncRequest(userId, new ArrayList<>());

        when(cartGateway.findByUserId(userId)).thenReturn(Optional.empty());
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(cartGateway.save(any(Cart.class))).thenAnswer(invocation -> {
            Cart cart = invocation.getArgument(0);
            cart.setCartId(UUID.randomUUID());
            cart.setCreatedAt(LocalDateTime.now());
            cart.setUpdatedAt(LocalDateTime.now());
            return cart;
        });

        Cart result = cartService.syncCart(request);

        assertNotNull(result);
        assertTrue(result.getItems().isEmpty());
    }

    @Test
    @DisplayName("[FE] Sync cart with null items list should succeed with empty cart")
    void syncCart_NullItemsList_ShouldSucceed() {
        CartSyncRequest request = new CartSyncRequest(userId, null);

        when(cartGateway.findByUserId(userId)).thenReturn(Optional.empty());
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(cartGateway.save(any(Cart.class))).thenAnswer(invocation -> {
            Cart cart = invocation.getArgument(0);
            cart.setCartId(UUID.randomUUID());
            cart.setCreatedAt(LocalDateTime.now());
            cart.setUpdatedAt(LocalDateTime.now());
            return cart;
        });

        Cart result = cartService.syncCart(request);

        assertNotNull(result);
        assertTrue(result.getItems().isEmpty());
    }

@Test
@DisplayName("[FE] Sync cart with item having null product ID should be filtered out")
void syncCart_ItemWithNullProductId_ShouldBeFiltered() {
CartSyncRequest.CartItem item = new CartSyncRequest.CartItem(null, variantId, 1);
CartSyncRequest request = new CartSyncRequest(userId, List.of(item));

when(cartGateway.findByUserId(userId)).thenReturn(Optional.empty());
when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
when(cartGateway.save(any(Cart.class))).thenAnswer(invocation -> {
Cart cart = invocation.getArgument(0);
cart.setCartId(UUID.randomUUID());
cart.setCreatedAt(LocalDateTime.now());
cart.setUpdatedAt(LocalDateTime.now());
return cart;
});

Cart result = cartService.syncCart(request);

assertNotNull(result);
assertTrue(result.getItems().isEmpty(), "Cart should be empty when all items have null product ID");
}

    @Test
    @DisplayName("[BC] Quantity at minimum (1) should succeed")
    void syncCart_QuantityAtMinimum_ShouldSucceed() {
        CartSyncRequest.CartItem item = new CartSyncRequest.CartItem(productId, variantId, 1);
        CartSyncRequest request = new CartSyncRequest(userId, List.of(item));

        when(cartGateway.findByUserId(userId)).thenReturn(Optional.empty());
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(productGateway.findById(productId)).thenReturn(Optional.of(testProduct));
        when(variantGateway.findById(variantId)).thenReturn(Optional.of(testVariant));
        when(cartGateway.save(any(Cart.class))).thenAnswer(invocation -> {
            Cart cart = invocation.getArgument(0);
            cart.setCartId(UUID.randomUUID());
            cart.setCreatedAt(LocalDateTime.now());
            cart.setUpdatedAt(LocalDateTime.now());
            return cart;
        });

        Cart result = cartService.syncCart(request);

        assertNotNull(result);
        assertEquals(1, result.getItems().get(0).getQuantity());
    }

    @Test
    @DisplayName("[BC] Sync cart updating existing cart should replace items")
    void syncCart_ExistingCart_ShouldReplaceItems() {
        Cart existingCart = Cart.builder()
                .cartId(UUID.randomUUID())
                .userId(userId)
                .items(new ArrayList<>())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        CartSyncRequest.CartItem item = new CartSyncRequest.CartItem(productId, variantId, 3);
        CartSyncRequest request = new CartSyncRequest(userId, List.of(item));

        when(cartGateway.findByUserId(userId)).thenReturn(Optional.of(existingCart));
        when(productGateway.findById(productId)).thenReturn(Optional.of(testProduct));
        when(variantGateway.findById(variantId)).thenReturn(Optional.of(testVariant));
        when(cartGateway.save(any(Cart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Cart result = cartService.syncCart(request);

        assertNotNull(result);
        assertEquals(1, result.getItems().size());
        assertEquals(3, result.getItems().get(0).getQuantity());
    }

    @Test
    @DisplayName("[FE] Multiple items with one invalid should process valid items")
    void syncCart_MultipleItemsWithOneInvalid_ShouldProcessValid() {
        UUID validProductId = UUID.randomUUID();
        UUID invalidProductId = UUID.randomUUID();

        Product validProduct = new Product();
        validProduct.setId(validProductId);
        validProduct.setTitle("Valid Product");
        validProduct.setActive(true);

        ProductVariant validVariant = new ProductVariant();
        validVariant.setId(UUID.randomUUID());
        validVariant.setProductId(validProductId);
        validVariant.setTitle("Valid Variant");
        validVariant.setPrice(new BigDecimal("50.00"));
        validVariant.setIsMain(true);
        validVariant.setActive(true);

        List<ProductVariant> variants = new ArrayList<>();
        variants.add(validVariant);
        validProduct.setVariants(variants);

        CartSyncRequest.CartItem validItem = new CartSyncRequest.CartItem(validProductId, validVariant.getId(), 2);
        CartSyncRequest.CartItem invalidItem = new CartSyncRequest.CartItem(invalidProductId, null, 1);
        CartSyncRequest request = new CartSyncRequest(userId, List.of(validItem, invalidItem));

        when(cartGateway.findByUserId(userId)).thenReturn(Optional.empty());
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(productGateway.findById(validProductId)).thenReturn(Optional.of(validProduct));
        when(variantGateway.findById(validVariant.getId())).thenReturn(Optional.of(validVariant));
        when(productGateway.findById(invalidProductId)).thenReturn(Optional.empty());
        when(cartGateway.save(any(Cart.class))).thenAnswer(invocation -> {
            Cart cart = invocation.getArgument(0);
            cart.setCartId(UUID.randomUUID());
            cart.setCreatedAt(LocalDateTime.now());
            cart.setUpdatedAt(LocalDateTime.now());
            return cart;
        });

        Cart result = cartService.syncCart(request);

        assertNotNull(result);
        assertEquals(1, result.getItems().size());
        assertEquals(validProductId, result.getItems().get(0).getProductId());
    }
}
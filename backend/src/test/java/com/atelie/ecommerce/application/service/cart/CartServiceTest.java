package com.atelie.ecommerce.application.service.cart;

import com.atelie.ecommerce.api.cart.dto.CartItemSyncRequestDTO;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.cart.model.Cart;
import com.atelie.ecommerce.domain.cart.model.CartItem;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.CartEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.CartItemEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.JpaCartRepository;
import com.atelie.ecommerce.infrastructure.persistence.cart.mapper.CartPersistenceMapper;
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
    private JpaProductRepository productRepository;
    @Mock
    private JpaProductVariantRepository variantRepository;
    @Mock
    private JpaUserRepository userRepository;
    @Mock
    private CartPersistenceMapper persistenceMapper;

    @InjectMocks
    private CartService cartService;

    private UUID userId;
    private UserEntity userEntity;
    private Cart domainCart;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        userEntity = UserEntity.builder().id(userId).email("test@test.com").build();
        domainCart = Cart.builder().userId(userId).items(new ArrayList<>()).build();
    }

    @Test
    void getCartByUserId_ShouldReturnExistingCart() {
        CartEntity entity = new CartEntity();
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(entity));
        when(persistenceMapper.toDomain(entity)).thenReturn(domainCart);

        Cart result = cartService.getCartByUserId(userId);

        assertNotNull(result);
        assertEquals(userId, result.getUserId());
        verify(persistenceMapper).toDomain(entity);
    }

    @Test
    void getCartByUserId_ShouldCreateNewCartIfNotFound() {
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(userRepository.findById(userId)).thenReturn(Optional.of(userEntity));
        when(cartRepository.save(any(CartEntity.class))).thenAnswer(i -> i.getArguments()[0]);
        when(persistenceMapper.toDomain(any(CartEntity.class))).thenReturn(domainCart);

        Cart result = cartService.getCartByUserId(userId);

        assertNotNull(result);
        verify(cartRepository).save(any(CartEntity.class));
        verify(persistenceMapper).toDomain(any(CartEntity.class));
    }

    @Test
    void getCartByUserId_ShouldThrowExceptionIfUserNotFound() {
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> cartService.getCartByUserId(userId));
    }

    @Test
    void syncCart_ShouldSyncItemsSuccessfully() {
        CartEntity cartEntity = CartEntity.builder().items(new ArrayList<>()).build();
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cartEntity));
        
        UUID productId = UUID.randomUUID();
        ProductEntity product = new ProductEntity();
        product.setId(productId);
        product.setActive(true);
        product.setName("Prod");
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        
        UUID variantId = UUID.randomUUID();
        ProductVariantEntity variant = new ProductVariantEntity();
        variant.setId(variantId);
        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));

        List<CartItemSyncRequestDTO> itemsData = List.of(
            new CartItemSyncRequestDTO(productId, variantId, 2)
        );

        var domainRequest = com.atelie.ecommerce.domain.cart.dto.CartSyncRequest.fromApiRequest(
            itemsData.toArray(new CartItemSyncRequestDTO[0]), userId);

        when(cartRepository.save(any(CartEntity.class))).thenAnswer(i -> i.getArguments()[0]);
        
        Cart domainResult = Cart.builder()
                .userId(userId)
                .items(List.of(CartItem.builder().productId(productId).variantId(variantId).quantity(2).build()))
                .build();
        when(persistenceMapper.toDomain(any(CartEntity.class))).thenReturn(domainResult);

        Cart result = cartService.syncCart(domainRequest);

        assertEquals(1, result.getItems().size());
        assertEquals(productId, result.getItems().get(0).getProductId());
        assertEquals(2, result.getItems().get(0).getQuantity());
        verify(cartRepository).save(cartEntity);
    }

    @Test
    void syncCart_ShouldThrowIfProductNotFound() {
        CartEntity cartEntity = CartEntity.builder().items(new ArrayList<>()).build();
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cartEntity));
        
        UUID productId = UUID.randomUUID();
        when(productRepository.findById(productId)).thenReturn(Optional.empty());

        List<CartItemSyncRequestDTO> itemsData = List.of(
            new CartItemSyncRequestDTO(productId, null, 1)
        );

        var domainRequest = com.atelie.ecommerce.domain.cart.dto.CartSyncRequest.fromApiRequest(
            itemsData.toArray(new CartItemSyncRequestDTO[0]), userId);

        assertThrows(BusinessException.class, () -> cartService.syncCart(domainRequest));
    }

    @Test
    void clearCart_ShouldClearItemsIfCartExists() {
        CartEntity cartEntity = new CartEntity();
        cartEntity.setItems(new ArrayList<>(List.of(new CartItemEntity())));
        
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cartEntity));

        cartService.clearCart(userId);

        assertTrue(cartEntity.getItems().isEmpty());
        verify(cartRepository).save(cartEntity);
    }

    @Test
    void clearCart_ShouldDoNothingIfCartNotFound() {
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.empty());

        cartService.clearCart(userId);

        verify(cartRepository, never()).save(any());
    }
}

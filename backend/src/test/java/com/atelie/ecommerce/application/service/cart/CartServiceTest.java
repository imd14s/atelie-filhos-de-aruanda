package com.atelie.ecommerce.application.service.cart;

import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.cart.dto.CartSyncRequest;
import com.atelie.ecommerce.domain.cart.gateway.CartGateway;
import com.atelie.ecommerce.domain.cart.model.Cart;
import com.atelie.ecommerce.domain.cart.model.CartItem;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.gateway.ProductVariantGateway;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * DDT: CartServiceTest - Matriz de Operações de Carrinho.
 * Valida a integridade da sincronização, criação e limpeza de carrinhos.
 */
@ExtendWith(MockitoExtension.class)
class CartServiceTest {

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

    @DisplayName("DDT: Obter/Criar Carrinho - Matriz de Estados do Usuário")
    @ParameterizedTest(name = "{0}: UserExists={1}, CartExists={2}")
    @MethodSource("provideGetCartScenarios")
    void getCart_DDT(String scenario, boolean userExists, boolean cartExists, Class<? extends Exception> expectedException) {
        UUID userId = UUID.randomUUID();
        
        if (cartExists) {
            when(cartGateway.findByUserId(userId)).thenReturn(Optional.of(Cart.builder().userId(userId).build()));
        } else {
            when(cartGateway.findByUserId(userId)).thenReturn(Optional.empty());
            if (userExists) {
                when(userRepository.findById(userId)).thenReturn(Optional.of(User.builder().id(userId).build()));
                when(cartGateway.save(any())).thenAnswer(i -> i.getArguments()[0]);
            } else {
                when(userRepository.findById(userId)).thenReturn(Optional.empty());
            }
        }

        if (expectedException != null) {
            assertThrows(expectedException, () -> cartService.getCartByUserId(userId));
        } else {
            Cart cart = cartService.getCartByUserId(userId);
            assertNotNull(cart);
            assertEquals(userId, cart.getUserId());
        }
    }

    private static Stream<Arguments> provideGetCartScenarios() {
        return Stream.of(
            Arguments.of("CF-Existente", true, true, null),
            Arguments.of("CF-Novo", true, false, null),
            Arguments.of("FE-UsuarioInexistente", false, false, BusinessException.class)
        );
    }

    @DisplayName("DDT: Sincronização de Itens - Matriz de Integridade")
    @ParameterizedTest(name = "{0}: Items={1}")
    @MethodSource("provideSyncScenarios")
    void syncCart_DDT(String scenario, int itemCount, int quantity, boolean productExists, boolean variantExists, Class<? extends Exception> expectedException) {
        UUID userId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        UUID variantId = UUID.randomUUID();
        
        when(cartGateway.findByUserId(userId)).thenReturn(Optional.of(Cart.builder().userId(userId).items(new ArrayList<>()).build()));
        
        List<CartSyncRequest.CartItem> items = new ArrayList<>();
        if (itemCount > 0) {
            items.add(new CartSyncRequest.CartItem(productId, variantId, quantity));
            
            // Mock product/variant only when needed (for success or FE cases, not for BC validation)
            if (expectedException == null || expectedException == BusinessException.class) {
                if (productExists && quantity >= 1 && quantity <= 99) {
                    when(productGateway.findById(productId)).thenReturn(Optional.of(Product.builder().id(productId).name("P1").price(BigDecimal.TEN).build()));
                    if (variantExists) {
                        when(variantGateway.findById(variantId)).thenReturn(Optional.of(ProductVariant.builder().id(variantId).price(BigDecimal.valueOf(15)).build()));
                    }
                } else if (!productExists) {
                    when(productGateway.findById(productId)).thenReturn(Optional.empty());
                }
            }
        }

        CartSyncRequest request = new CartSyncRequest(userId, items);

        if (expectedException != null) {
            assertThrows(expectedException, () -> cartService.syncCart(request));
        } else {
            when(cartGateway.save(any())).thenAnswer(i -> i.getArguments()[0]);
            Cart result = cartService.syncCart(request);
            assertEquals(itemCount, result.getItems().size());
            if (itemCount > 0) {
                assertEquals(quantity, result.getItems().get(0).getQuantity());
                assertEquals(BigDecimal.valueOf(15), result.getItems().get(0).getPrice());
            }
        }
    }

    private static Stream<Arguments> provideSyncScenarios() {
        return Stream.of(
            Arguments.of("CF-SucessoCompleto", 1, 2, true, true, null),
            Arguments.of("FE-ProdutoNaoEncontrado", 1, 2, false, false, BusinessException.class),
            Arguments.of("FE-VarianteNaoEncontrada", 1, 2, true, false, BusinessException.class),
            Arguments.of("CF-Vazio", 0, 0, false, false, null),
            Arguments.of("BC-QuantidadeMaxima-99", 1, 99, true, true, null),
            Arguments.of("BC-QuantidadeExcedeLimite-100", 1, 100, true, true, BusinessException.class),
            Arguments.of("BC-QuantidadeInvalida-0", 1, 0, true, true, BusinessException.class)
        );
    }

    @Test
    @DisplayName("DDT: Limpeza de Carrinho - Caso Feliz")
    void clearCart_ShouldResetItems() {
        UUID userId = UUID.randomUUID();
        Cart cart = Cart.builder()
                .userId(userId)
                .items(new ArrayList<>(List.of(CartItem.builder().build())))
                .build();
        
        when(cartGateway.findByUserId(userId)).thenReturn(Optional.of(cart));
        
        cartService.clearCart(userId);
        
        assertTrue(cart.getItems().isEmpty());
        verify(cartGateway).save(cart);
    }
}

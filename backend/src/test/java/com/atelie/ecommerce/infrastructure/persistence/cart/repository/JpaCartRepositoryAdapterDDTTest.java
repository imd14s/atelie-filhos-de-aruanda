package com.atelie.ecommerce.infrastructure.persistence.cart.repository;

import com.atelie.ecommerce.domain.cart.model.Cart;
import com.atelie.ecommerce.domain.cart.model.CartItem;
import com.atelie.ecommerce.domain.cart.repository.CartRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.CartEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.CartItemEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.JpaCartItemRepository;
import com.atelie.ecommerce.infrastructure.persistence.cart.JpaCartRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class JpaCartRepositoryAdapterDDTTest {

    @Mock
    private JpaCartRepository jpaCartRepository;

    @Mock
    private JpaCartItemRepository jpaCartItemRepository;

    @Mock
    private JpaUserRepository jpaUserRepository;

    @Mock
    private JpaProductRepository jpaProductRepository;

    @Mock
    private JpaProductVariantRepository jpaProductVariantRepository;

    @InjectMocks
    private JpaCartRepositoryAdapter adapter;

    private UUID userId;
    private UUID cartId;
    private UUID productId;
    private UUID variantId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        cartId = UUID.randomUUID();
        productId = UUID.randomUUID();
        variantId = UUID.randomUUID();
    }

    @Nested
    @DisplayName("FindByUserId - Buscar Carrinho por ID de Usuário")
    class FindByUserId {

        @ParameterizedTest
        @MethodSource("provideFindByUserIdScenarios")
        @DisplayName("[CF] {0}")
        void findByUserId_Scenarios(FindByUserIdScenario scenario) {
            if (scenario.cartExists()) {
                UserEntity user = mock(UserEntity.class);
                when(user.getId()).thenReturn(userId);

                CartEntity cartEntity = mock(CartEntity.class);
                when(cartEntity.getId()).thenReturn(cartId);
                when(cartEntity.getUser()).thenReturn(user);
                when(cartEntity.getCreatedAt()).thenReturn(LocalDateTime.now());
                when(cartEntity.getUpdatedAt()).thenReturn(LocalDateTime.now());

                CartItemEntity itemEntity = mock(CartItemEntity.class);
                when(itemEntity.getId()).thenReturn(UUID.randomUUID());
                when(itemEntity.getCart()).thenReturn(cartEntity);
                when(itemEntity.getQuantity()).thenReturn(2);
                when(itemEntity.getAddedAt()).thenReturn(LocalDateTime.now());

                ProductEntity product = mock(ProductEntity.class);
                when(product.getId()).thenReturn(productId);
                when(product.getName()).thenReturn("Produto Teste");
                when(itemEntity.getProduct()).thenReturn(product);

                ProductVariantEntity variant = mock(ProductVariantEntity.class);
                when(variant.getId()).thenReturn(variantId);
                when(itemEntity.getVariant()).thenReturn(variant);

                List<CartItemEntity> items = new ArrayList<>();
                items.add(itemEntity);
                when(cartEntity.getItems()).thenReturn(items);

                when(jpaCartRepository.findByUserId(userId)).thenReturn(Optional.of(cartEntity));
            } else {
                when(jpaCartRepository.findByUserId(userId)).thenReturn(Optional.empty());
            }

            Optional<Cart> result = adapter.findByUserId(userId);

            if (scenario.cartExists()) {
                assertTrue(result.isPresent());
                assertEquals(userId, result.get().getUserId());
            } else {
                assertTrue(result.isEmpty());
            }
        }

        static java.util.stream.Stream<FindByUserIdScenario> provideFindByUserIdScenarios() {
            return java.util.stream.Stream.of(
                new FindByUserIdScenario("T01: Carrinho existe retorna carrinho", true),
                new FindByUserIdScenario("T02: Carrinho não existe retorna empty", false)
            );
        }

        record FindByUserIdScenario(String description, boolean cartExists) {}
    }

    @Nested
    @DisplayName("Save - Salvar Carrinho")
    class SaveCart {

        @ParameterizedTest
        @MethodSource("provideSaveScenarios")
        @DisplayName("[CF] {0}")
        void save_Scenarios(SaveScenario scenario) {
            Cart cart = Cart.builder()
                .id(scenario.cartId() != null ? scenario.cartId() : null)
                .userId(userId)
                .items(new ArrayList<>())
                .build();

            if (scenario.userExists()) {
                UserEntity user = mock(UserEntity.class);
                when(user.getId()).thenReturn(userId);
                when(jpaUserRepository.findById(userId)).thenReturn(Optional.of(user));
            } else {
                when(jpaUserRepository.findById(userId)).thenReturn(Optional.empty());
            }

            if (scenario.cartId() != null) {
                when(jpaCartRepository.findById(scenario.cartId())).thenReturn(Optional.of(mock(CartEntity.class)));
            } else {
                when(jpaCartRepository.findById(any())).thenReturn(Optional.empty());
            }

            CartEntity savedEntity = mock(CartEntity.class);
            UserEntity savedUser = mock(UserEntity.class);
            when(savedUser.getId()).thenReturn(userId);
            when(savedEntity.getId()).thenReturn(cartId != null ? cartId : UUID.randomUUID());
            when(savedEntity.getUser()).thenReturn(savedUser);
            when(jpaCartRepository.save(any(CartEntity.class))).thenReturn(savedEntity);

            if (scenario.expectedError()) {
                assertThrows(RuntimeException.class, () -> adapter.save(cart));
            } else {
                Cart result = adapter.save(cart);
                assertNotNull(result);
                assertEquals(userId, result.getUserId());
            }
        }

        static java.util.stream.Stream<SaveScenario> provideSaveScenarios() {
            return java.util.stream.Stream.of(
                new SaveScenario("T03: Salvar carrinho vazio com usuário válido", true, null, false),
                new SaveScenario("T04: Usuário não existe lança exceção", false, null, true)
            );
        }

        record SaveScenario(String description, boolean userExists, UUID cartId, boolean expectedError) {}
    }

    @Nested
    @DisplayName("DeleteByUserId - Deletar Carrinho por ID de Usuário")
    class DeleteByUserId {

        @Test
        @DisplayName("[CF] T05: Deletar carrinho por userId")
        void deleteByUserId_Success() {
            doNothing().when(jpaCartRepository).deleteByUserId(userId);

            adapter.deleteByUserId(userId);

            verify(jpaCartRepository).deleteByUserId(userId);
        }
    }
}
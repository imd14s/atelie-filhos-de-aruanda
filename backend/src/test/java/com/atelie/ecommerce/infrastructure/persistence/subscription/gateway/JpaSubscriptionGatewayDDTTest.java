package com.atelie.ecommerce.infrastructure.persistence.subscription.gateway;

import com.atelie.ecommerce.domain.subscription.model.Subscription;
import com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionItemEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionRepository;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class JpaSubscriptionGatewayDDTTest {

    @Mock
    private JpaSubscriptionRepository repository;

    @InjectMocks
    private JpaSubscriptionGateway gateway;

    private UUID subscriptionId;
    private UUID userId;
    private UUID planId;
    private UUID productId;

    @BeforeEach
    void setUp() {
        subscriptionId = UUID.randomUUID();
        userId = UUID.randomUUID();
        planId = UUID.randomUUID();
        productId = UUID.randomUUID();
    }

    private SubscriptionEntity createMockSubscriptionEntity(boolean withItems) {
        UserEntity user = mock(UserEntity.class);
        when(user.getId()).thenReturn(userId);

        SubscriptionPlanEntity plan = mock(SubscriptionPlanEntity.class);
        when(plan.getId()).thenReturn(planId);
        when(plan.getName()).thenReturn("Plano Mensal");

        SubscriptionEntity entity = mock(SubscriptionEntity.class);
        when(entity.getId()).thenReturn(subscriptionId);
        when(entity.getUser()).thenReturn(user);
        when(entity.getPlan()).thenReturn(plan);
        when(entity.getStatus()).thenReturn("ACTIVE");
        when(entity.getFrequency()).thenReturn("MONTHLY");
        when(entity.getTotalPrice()).thenReturn(new BigDecimal("99.90"));
        when(entity.getNextBillingAt()).thenReturn(LocalDateTime.now().plusMonths(1));
        when(entity.getCreatedAt()).thenReturn(LocalDateTime.now());

        if (withItems) {
            ProductEntity product = mock(ProductEntity.class);
            when(product.getId()).thenReturn(productId);
            when(product.getName()).thenReturn("Produto Teste");

            SubscriptionItemEntity item = mock(SubscriptionItemEntity.class);
            when(item.getProduct()).thenReturn(product);
            when(item.getQuantity()).thenReturn(2);
            when(item.getUnitPrice()).thenReturn(new BigDecimal("49.95"));

            when(entity.getItems()).thenReturn(List.of(item));
        } else {
            when(entity.getItems()).thenReturn(List.of());
        }

        return entity;
    }

    @Nested
    @DisplayName("Save - Salvar Assinatura")
    class SaveSubscription {

        @Test
        @DisplayName("[CF] T01: Salvar assinatura retorna domain")
        void save_ReturnsDomain() {
            Subscription subscription = Subscription.builder()
                .id(subscriptionId)
                .userId(userId)
                .planId(planId)
                .planName("Plano Mensal")
                .status("ACTIVE")
                .frequency("MONTHLY")
                .totalPrice(new BigDecimal("99.90"))
                .items(List.of())
                .build();

            Subscription result = gateway.save(subscription);

            assertNotNull(result);
            assertEquals(subscriptionId, result.getId());
            assertEquals(userId, result.getUserId());
        }
    }

    @Nested
    @DisplayName("FindById - Buscar Assinatura por ID")
    class FindById {

        @ParameterizedTest
        @MethodSource("provideFindByIdScenarios")
        @DisplayName("{0}")
        @MockitoSettings(strictness = Strictness.LENIENT)
void findById_Scenarios(FindByIdScenario scenario) {
        // Criar mocks usando o método existente
        SubscriptionEntity mockEntity = createMockSubscriptionEntity(scenario.withItems());

        if (scenario.subscriptionExists()) {
                doReturn(Optional.of(mockEntity))
                    .when(repository).findById(subscriptionId);
            } else {
                doReturn(Optional.empty())
                    .when(repository).findById(subscriptionId);
            }

            Optional<Subscription> result = gateway.findById(subscriptionId);

            if (scenario.subscriptionExists()) {
                assertTrue(result.isPresent());
                assertEquals(subscriptionId, result.get().getId());
                assertEquals(userId, result.get().getUserId());
                assertEquals("ACTIVE", result.get().getStatus());
                assertEquals("MONTHLY", result.get().getFrequency());

                if (scenario.withItems()) {
                    assertNotNull(result.get().getItems());
                    assertFalse(result.get().getItems().isEmpty());
                }
            } else {
                assertTrue(result.isEmpty());
            }
        }

        static java.util.stream.Stream<FindByIdScenario> provideFindByIdScenarios() {
            return java.util.stream.Stream.of(
                new FindByIdScenario("[CF] T02: Assinatura existe sem itens", true, false),
                new FindByIdScenario("[CF] T03: Assinatura existe com itens", true, true),
                new FindByIdScenario("[BC] T04: Assinatura não existe", false, false)
            );
        }

        record FindByIdScenario(String description, boolean subscriptionExists, boolean withItems) {}
    }

    @Nested
    @DisplayName("FindByUserId - Buscar Assinaturas por Usuário")
    class FindByUserId {

        @ParameterizedTest
        @MethodSource("provideFindByUserIdScenarios")
        @DisplayName("{0}")
        void findByUserId_Scenarios(FindByUserIdScenario scenario) {
            if (scenario.hasSubscriptions()) {
                SubscriptionEntity entity = createMockSubscriptionEntity(false);
                when(repository.findByUserId(userId)).thenReturn(List.of(entity));
            } else {
                when(repository.findByUserId(userId)).thenReturn(List.of());
            }

            List<Subscription> result = gateway.findByUserId(userId);

            if (scenario.hasSubscriptions()) {
                assertFalse(result.isEmpty());
                assertEquals(1, result.size());
                assertEquals(userId, result.get(0).getUserId());
            } else {
                assertTrue(result.isEmpty());
            }
        }

static java.util.stream.Stream<FindByUserIdScenario> provideFindByUserIdScenarios() {
    return java.util.stream.Stream.of(
        new FindByUserIdScenario("[CF] T05: Usuário tem assinaturas", true),
        new FindByUserIdScenario("[BC] T06: Usuário sem assinaturas", false)
    );
}

        record FindByUserIdScenario(String description, boolean hasSubscriptions) {}
    }

    @Nested
    @DisplayName("DeleteById - Deletar Assinatura")
    class DeleteById {

        @Test
        @DisplayName("[CF] T07: Deletar assinatura por ID")
        void deleteById_Success() {
            doNothing().when(repository).deleteById(subscriptionId);

            gateway.deleteById(subscriptionId);

            verify(repository).deleteById(subscriptionId);
        }
    }

    @Nested
    @DisplayName("Mapeamento de Itens - Verificar conversão de SubscriptionItem")
    class ItemMapping {

        @Test
        @DisplayName("[CF] T08: Mapear item com todos os campos")
        void mapItem_WithAllFields() {
            UUID itemId = UUID.randomUUID();

            UserEntity user = mock(UserEntity.class);
            when(user.getId()).thenReturn(userId);

            SubscriptionPlanEntity plan = mock(SubscriptionPlanEntity.class);
            when(plan.getId()).thenReturn(planId);
            when(plan.getName()).thenReturn("Plano Teste");

            ProductEntity product = mock(ProductEntity.class);
            when(product.getId()).thenReturn(productId);
            when(product.getName()).thenReturn("Produto Teste");

            SubscriptionItemEntity item = mock(SubscriptionItemEntity.class);
            when(item.getId()).thenReturn(itemId);
            when(item.getProduct()).thenReturn(product);
            when(item.getQuantity()).thenReturn(3);
            when(item.getUnitPrice()).thenReturn(new BigDecimal("29.90"));

            SubscriptionEntity entity = mock(SubscriptionEntity.class);
            when(entity.getId()).thenReturn(subscriptionId);
            when(entity.getUser()).thenReturn(user);
            when(entity.getPlan()).thenReturn(plan);
            when(entity.getStatus()).thenReturn("ACTIVE");
            when(entity.getFrequency()).thenReturn("WEEKLY");
            when(entity.getTotalPrice()).thenReturn(new BigDecimal("89.70"));
            when(entity.getNextBillingAt()).thenReturn(LocalDateTime.now().plusWeeks(1));
            when(entity.getCreatedAt()).thenReturn(LocalDateTime.now());
            when(entity.getItems()).thenReturn(List.of(item));

            when(repository.findById(subscriptionId)).thenReturn(Optional.of(entity));

            Optional<Subscription> result = gateway.findById(subscriptionId);

            assertTrue(result.isPresent());
            assertNotNull(result.get().getItems());
            assertEquals(1, result.get().getItems().size());

            Subscription.SubscriptionItem mappedItem = result.get().getItems().get(0);
            assertEquals(productId, mappedItem.getProductId());
            assertEquals("Produto Teste", mappedItem.getProductName());
            assertEquals(3, mappedItem.getQuantity());
            assertEquals(new BigDecimal("29.90"), mappedItem.getUnitPrice());
        }

        @Test
        @DisplayName("[BC] T09: Mapear itens nulos retorna lista vazia")
        void mapItem_NullItems() {
            UserEntity user = mock(UserEntity.class);
            when(user.getId()).thenReturn(userId);

            SubscriptionPlanEntity plan = mock(SubscriptionPlanEntity.class);
            when(plan.getId()).thenReturn(planId);
            when(plan.getName()).thenReturn("Plano Teste");

            SubscriptionEntity entity = mock(SubscriptionEntity.class);
            when(entity.getId()).thenReturn(subscriptionId);
            when(entity.getUser()).thenReturn(user);
            when(entity.getPlan()).thenReturn(plan);
            when(entity.getStatus()).thenReturn("ACTIVE");
            when(entity.getFrequency()).thenReturn("MONTHLY");
            when(entity.getTotalPrice()).thenReturn(new BigDecimal("99.90"));
            when(entity.getNextBillingAt()).thenReturn(LocalDateTime.now().plusMonths(1));
            when(entity.getCreatedAt()).thenReturn(LocalDateTime.now());
            when(entity.getItems()).thenReturn(null);

            when(repository.findById(subscriptionId)).thenReturn(Optional.of(entity));

            Optional<Subscription> result = gateway.findById(subscriptionId);

            assertTrue(result.isPresent());
            assertNotNull(result.get().getItems());
            assertTrue(result.get().getItems().isEmpty());
        }
    }
}

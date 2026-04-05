package com.atelie.ecommerce.application.mapper;

import com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionFrequencyRuleEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanProductEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SubscriptionPlanMapperDDTTest {

    @Nested
    @DisplayName("SubscriptionPlanEntity -> Domain Mapping - DDT")
    class ToDomainMapping {

        @ParameterizedTest(name = "{0}")
        @MethodSource("provideEntityScenarios")
        void toDomain_Scenarios(EntityScenario scenario) {
            SubscriptionPlan domain = SubscriptionPlanMapper.toDomain(scenario.entity());

            if (scenario.entity() == null) {
                assertNull(domain);
            } else {
                assertNotNull(domain);
                assertEquals(scenario.entity().getId(), domain.getId());
                assertEquals(scenario.entity().getName(), domain.getName());
                assertEquals(scenario.expectedFrequencyCount(), domain.getFrequencyRules().size());
                assertEquals(scenario.expectedProductCount(), domain.getProducts().size());
            }
        }

        static Stream<EntityScenario> provideEntityScenarios() {
            UUID planId = UUID.randomUUID();
            
            // Cenário 1: Entidade completa com regras e produtos
            SubscriptionFrequencyRuleEntity rule = mock(SubscriptionFrequencyRuleEntity.class);
            when(rule.getId()).thenReturn(UUID.randomUUID());
            when(rule.getFrequency()).thenReturn("MONTHLY");
            
            SubscriptionPlanProductEntity planProduct = mock(SubscriptionPlanProductEntity.class);
            ProductEntity product = mock(ProductEntity.class);
            when(product.getId()).thenReturn(UUID.randomUUID());
            when(product.getName()).thenReturn("Product A");
            when(planProduct.getProduct()).thenReturn(product);
            when(planProduct.getQuantity()).thenReturn(2);

            SubscriptionPlanEntity fullEntity = SubscriptionPlanEntity.builder()
                    .id(planId)
                    .name("Premium Plan")
                    .type("FIXED")
                    .frequencyRules(List.of(rule))
                    .products(List.of(planProduct))
                    .build();

            // Cenário 2: Entidade com listas nulas (deve retornar listas vazias no domínio)
            SubscriptionPlanEntity nullListsEntity = new SubscriptionPlanEntity();
            nullListsEntity.setId(planId);
            nullListsEntity.setName("Minimal Plan");
            nullListsEntity.setFrequencyRules(null);
            nullListsEntity.setProducts(null);

            return Stream.of(
                new EntityScenario("T01: [CF] Mapeamento completo com coleções", fullEntity, 1, 1),
                new EntityScenario("T02: [BC] Mapeamento com coleções nulas", nullListsEntity, 0, 0),
                new EntityScenario("T03: [BC] Entidade nula", null, 0, 0)
            );
        }
    }

    record EntityScenario(String description, SubscriptionPlanEntity entity, int expectedFrequencyCount, int expectedProductCount) {}
}

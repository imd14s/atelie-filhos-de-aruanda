package com.atelie.ecommerce.infrastructure.persistence.subscription.repository;

import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class SubscriptionPlanRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private JpaSubscriptionPlanRepository repository;

    record ConstraintTestCase(
            String description,
            String type,
            String name,
            Class<? extends Throwable> expectedException
    ) {}

    @ParameterizedTest(name = "{0}")
    @MethodSource("constraintScenarios")
    void constraints_Ddt(ConstraintTestCase testCase) {
        SubscriptionPlanEntity plan = SubscriptionPlanEntity.builder()
                .type(testCase.type)
                .name(testCase.name)
                .basePrice(BigDecimal.TEN)
                .build();

        if (testCase.expectedException != null) {
            assertThrows(testCase.expectedException, () -> {
                entityManager.persistAndFlush(plan);
            });
        } else {
            assertDoesNotThrow(() -> {
                entityManager.persistAndFlush(plan);
                assertNotNull(plan.getId());
                assertTrue(plan.getActive());
            });
        }
    }

    static Stream<Arguments> constraintScenarios() {
        return Stream.of(
                Arguments.of(new ConstraintTestCase("Sucesso", "FIXED", "Plano Mensal", null)),
                Arguments.of(new ConstraintTestCase("Erro: Tipo Nulo", null, "Plano", Exception.class)),
                Arguments.of(new ConstraintTestCase("Erro: Nome Nulo", "FIXED", null, Exception.class))
        );
    }

    @Test
    @DisplayName("Busca por Planos Ativos")
    void findByActiveTrue_Works() {
        SubscriptionPlanEntity p1 = SubscriptionPlanEntity.builder()
                .type("FIXED")
                .name("Ativo")
                .active(true)
                .build();
        SubscriptionPlanEntity p2 = SubscriptionPlanEntity.builder()
                .type("FIXED")
                .name("Inativo")
                .active(false)
                .build();
        
        entityManager.persistAndFlush(p1);
        entityManager.persistAndFlush(p2);

        var activePlans = repository.findByActiveTrue();
        assertEquals(1, activePlans.size());
        assertEquals("Ativo", activePlans.get(0).getName());
    }
}

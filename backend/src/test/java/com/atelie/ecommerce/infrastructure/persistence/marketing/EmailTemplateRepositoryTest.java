package com.atelie.ecommerce.infrastructure.persistence.marketing;

import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailTemplateEntity;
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

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class EmailTemplateRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private JpaEmailTemplateRepository repository;

    record ConstraintTestCase(
            String description,
            String name,
            String subject,
            String content,
            Class<? extends Throwable> expectedException
    ) {}

    @ParameterizedTest(name = "{0}")
    @MethodSource("constraintScenarios")
    void constraints_Ddt(ConstraintTestCase testCase) {
        EmailTemplateEntity entity = EmailTemplateEntity.builder()
                .name(testCase.name)
                .subject(testCase.subject)
                .content(testCase.content)
                .build();

        if (testCase.expectedException != null) {
            assertThrows(testCase.expectedException, () -> {
                entityManager.persistAndFlush(entity);
            });
        } else {
            assertDoesNotThrow(() -> {
                entityManager.persistAndFlush(entity);
                assertNotNull(entity.getId());
            });
        }
    }

    static Stream<Arguments> constraintScenarios() {
        return Stream.of(
                Arguments.of(new ConstraintTestCase("Sucesso", "Welcome", "Hello", "Welcome content", null)),
                Arguments.of(new ConstraintTestCase("Erro: Nome Nulo", null, "Sub", "Cont", Exception.class)),
                Arguments.of(new ConstraintTestCase("Erro: Assunto Nulo", "Name", null, "Cont", Exception.class)),
                Arguments.of(new ConstraintTestCase("Erro: Conteudo Nulo", "Name", "Sub", null, Exception.class))
        );
    }

    @Test
    @DisplayName("Busca por AutomationType e Ativo")
    void findByAutomationTypeAndIsActiveTrue_Works() {
        EmailTemplateEntity t1 = EmailTemplateEntity.builder()
                .name("Order Confirmation")
                .subject("Confirmed")
                .content("Content")
                .automationType(AutomationType.ORDER_CONFIRM)
                .isActive(true)
                .build();
        entityManager.persistAndFlush(t1);

        var found = repository.findByAutomationTypeAndIsActiveTrue(AutomationType.ORDER_CONFIRM);
        assertTrue(found.isPresent());
        assertEquals("Order Confirmation", found.get().getName());
    }
}

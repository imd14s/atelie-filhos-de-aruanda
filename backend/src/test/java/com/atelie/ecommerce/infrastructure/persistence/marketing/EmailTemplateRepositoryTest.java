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
            String slug,
            String name,
            String subject,
            String content,
            Class<? extends Throwable> expectedException
    ) {}

    @ParameterizedTest(name = "{0}")
    @MethodSource("constraintScenarios")
    void constraints_Ddt(ConstraintTestCase testCase) {
        EmailTemplateEntity entity = EmailTemplateEntity.builder()
                .slug(testCase.slug)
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
                assertEquals(testCase.slug.toUpperCase(), entity.getSlug());
            });
        }
    }

    static Stream<Arguments> constraintScenarios() {
        return Stream.of(
                Arguments.of(new ConstraintTestCase("Sucesso", "welcome", "Welcome", "Hello", "Welcome content", null)),
                Arguments.of(new ConstraintTestCase("Erro: Slug Nulo", null, "Name", "Sub", "Cont", Exception.class)),
                Arguments.of(new ConstraintTestCase("Erro: Nome Nulo", "S1", null, "Sub", "Cont", Exception.class)),
                Arguments.of(new ConstraintTestCase("Erro: Assunto Nulo", "S2", "Name", null, "Cont", Exception.class)),
                Arguments.of(new ConstraintTestCase("Erro: Conteudo Nulo", "S3", "Name", "Sub", null, Exception.class))
        );
    }

    @Test
    @DisplayName("Erro: Slug Duplicado")
    void duplicateSlug_ThrowsException() {
        EmailTemplateEntity t1 = EmailTemplateEntity.builder()
                .slug("TEMPLATE1")
                .name("Name 1")
                .subject("Sub 1")
                .content("Content 1")
                .build();
        entityManager.persistAndFlush(t1);

        EmailTemplateEntity t2 = EmailTemplateEntity.builder()
                .slug("template1") 
                .name("Name 2")
                .subject("Sub 2")
                .content("Content 2")
                .build();

        assertThrows(Exception.class, () -> {
            entityManager.persistAndFlush(t2);
        });
    }

    @Test
    @DisplayName("Busca por AutomationType e Ativo")
    void findByAutomationTypeAndIsActiveTrue_Works() {
        EmailTemplateEntity t1 = EmailTemplateEntity.builder()
                .slug("ORDER_CONF")
                .name("Order Confirmation")
                .subject("Confirmed")
                .content("Content")
                .automationType(AutomationType.ORDER_CONFIRM)
                .isActive(true)
                .build();
        entityManager.persistAndFlush(t1);

        var found = repository.findByAutomationTypeAndIsActiveTrue(AutomationType.ORDER_CONFIRM);
        assertTrue(found.isPresent());
        assertEquals("ORDER_CONF", found.get().getSlug());
    }
}

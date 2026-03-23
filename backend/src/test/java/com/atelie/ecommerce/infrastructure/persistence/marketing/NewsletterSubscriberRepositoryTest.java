package com.atelie.ecommerce.infrastructure.persistence.marketing;

import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.NewsletterSubscriberEntity;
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
class NewsletterSubscriberRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private JpaNewsletterSubscriberRepository repository;

    record ConstraintTestCase(
            String description,
            String email,
            Class<? extends Throwable> expectedException
    ) {}

    @ParameterizedTest(name = "{0}")
    @MethodSource("constraintScenarios")
    void constraints_Ddt(ConstraintTestCase testCase) {
        NewsletterSubscriberEntity entity = NewsletterSubscriberEntity.builder()
                .email(testCase.email)
                .build();

        if (testCase.expectedException != null) {
            assertThrows(testCase.expectedException, () -> {
                entityManager.persistAndFlush(entity);
            });
        } else {
            assertDoesNotThrow(() -> {
                entityManager.persistAndFlush(entity);
                assertNotNull(entity.getSubscribedAt());
                assertFalse(entity.getEmailVerified());
                assertTrue(entity.getActive());
            });
        }
    }

    static Stream<Arguments> constraintScenarios() {
        return Stream.of(
                Arguments.of(new ConstraintTestCase("Sucesso", "test@example.com", null)),
                Arguments.of(new ConstraintTestCase("Erro: Email Nulo", null, Exception.class))
        );
    }

    @Test
    @DisplayName("Erro: Email Duplicado")
    void duplicateEmail_ThrowsException() {
        NewsletterSubscriberEntity s1 = NewsletterSubscriberEntity.builder()
                .email("dup@example.com")
                .build();
        entityManager.persistAndFlush(s1);

        NewsletterSubscriberEntity s2 = NewsletterSubscriberEntity.builder()
                .email("dup@example.com")
                .build();

        assertThrows(Exception.class, () -> {
            entityManager.persistAndFlush(s2);
        });
    }
}

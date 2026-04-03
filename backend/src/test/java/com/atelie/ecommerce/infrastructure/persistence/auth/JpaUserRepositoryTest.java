package com.atelie.ecommerce.infrastructure.persistence.auth;

import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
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
class JpaUserRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private JpaUserRepository repository;

    record ConstraintTestCase(
            String description,
            String name,
            String email,
            String password,
            String role,
            Class<? extends Throwable> expectedException
    ) {}

    @ParameterizedTest(name = "{0}")
    @MethodSource("constraintScenarios")
    void constraints_Ddt(ConstraintTestCase testCase) {
        UserEntity user = UserEntity.builder()
                .name(testCase.name)
                .email(testCase.email)
                .password(testCase.password)
                .role(testCase.role)
                .build();

        if (testCase.expectedException != null) {
            assertThrows(testCase.expectedException, () -> {
                entityManager.persistAndFlush(user);
            });
        } else {
            assertDoesNotThrow(() -> {
                entityManager.persistAndFlush(user);
                assertNotNull(user.getId());
            });
        }
    }

    static Stream<Arguments> constraintScenarios() {
        return Stream.of(
                Arguments.of(new ConstraintTestCase("Sucesso", "User", "jpa.user@test.com", "pass", "CUSTOMER", null)),
                Arguments.of(new ConstraintTestCase("Erro: Nome Nulo", null, "jpa.user2@test.com", "pass", "CUSTOMER", Exception.class)),
                Arguments.of(new ConstraintTestCase("Erro: Email Nulo", "User", null, "pass", "CUSTOMER", Exception.class)),
                Arguments.of(new ConstraintTestCase("Erro: Senha Nula", "User", "jpa.user3@test.com", null, "CUSTOMER", Exception.class))
        );
    }

    @Test
    @DisplayName("Erro: Email Duplicado")
    void duplicateEmail_ThrowsException() {
        UserEntity u1 = UserEntity.builder()
                .name("User 1")
                .email("duplicate-test@example.com")
                .password("pass")
                .role("CUSTOMER")
                .build();
        entityManager.persistAndFlush(u1);
 
        UserEntity u2 = UserEntity.builder()
                .name("User 2")
                .email("duplicate-test@example.com")
                .password("pass")
                .role("CUSTOMER")
                .build();
 
        assertThrows(Exception.class, () -> {
            entityManager.persistAndFlush(u2);
        });
    }

    @Test
    @DisplayName("Busca e Verificacao por Email")
    void emailQueries_Work() {
        UserEntity u1 = UserEntity.builder()
                .name("User")
                .email("jpa.find@test.com")
                .password("pass")
                .role("CUSTOMER")
                .build();
        entityManager.persistAndFlush(u1);

        assertTrue(repository.existsByEmail("jpa.find@test.com"));
        assertFalse(repository.existsByEmail("jpa.notfound@test.com"));
        
        var found = repository.findByEmail("jpa.find@test.com");
        assertTrue(found.isPresent());
        assertEquals("User", found.get().getName());
    }

    @Test
    @DisplayName("Contagem por Role e Verificacao")
    void roleCounts_Work() {
        UserEntity admin = new UserEntity("Admin", "jpa.admin@test.com", "pass", "ADMIN");
        admin.setEmailVerified(true);
        entityManager.persistAndFlush(admin);

        UserEntity customer = new UserEntity("Customer", "jpa.cust@test.com", "pass", "CUSTOMER");
        customer.setEmailVerified(false);
        entityManager.persistAndFlush(customer);

        assertEquals(1, repository.countByRole("ADMIN"));
        assertEquals(1, repository.countByRole("CUSTOMER"));
        assertEquals(1, repository.countByRoleAndEmailVerifiedTrue("ADMIN"));
        assertEquals(0, repository.countByRoleAndEmailVerifiedTrue("CUSTOMER"));
    }
}

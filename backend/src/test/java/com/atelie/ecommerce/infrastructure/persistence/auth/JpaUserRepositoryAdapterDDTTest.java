package com.atelie.ecommerce.infrastructure.persistence.auth;

import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JpaUserRepositoryAdapterDDTTest {

    @Mock
    private JpaUserRepository jpaUserRepository;

    @InjectMocks
    private JpaUserRepositoryAdapter adapter;

    @BeforeEach
    void setUp() {
    }

    @Nested
    @DisplayName("Busca de Usuários")
    class FindUsers {

        @ParameterizedTest
        @MethodSource("provideFindScenarios")
        @DisplayName("[CF/BC] {0}")
        void findByEmail_Scenarios(FindScenario scenario) {
            if (scenario.entity() != null) {
                when(jpaUserRepository.findByEmail(scenario.email())).thenReturn(Optional.of(scenario.entity()));
            } else {
                when(jpaUserRepository.findByEmail(scenario.email())).thenReturn(Optional.empty());
            }

            Optional<User> result = adapter.findByEmail(scenario.email());

            if (scenario.exists()) {
                assertTrue(result.isPresent());
                assertEquals(scenario.email(), result.get().getEmail());
            } else {
                assertTrue(result.isEmpty());
            }
        }

        static Stream<FindScenario> provideFindScenarios() {
            UserEntity entity = new UserEntity();
            entity.setEmail("found@test.com");
            entity.setName("Found User");
            entity.setRole("CUSTOMER");

            return Stream.of(
                new FindScenario("CF: Usuário localizado por email", "found@test.com", true, entity),
                new FindScenario("BC: Usuário não localizado", "missing@test.com", false, null)
            );
        }

        record FindScenario(String description, String email, boolean exists, UserEntity entity) {}
    }

    @Nested
    @DisplayName("Persistência de Usuários")
    class PersistenceUsers {

        @ParameterizedTest
        @MethodSource("provideSaveScenarios")
        @DisplayName("[CF/FE] {0}")
        void save_Scenarios(SaveScenario scenario) {
            if (scenario.shouldFail()) {
                when(jpaUserRepository.save(any(UserEntity.class))).thenThrow(new RuntimeException("DB Error"));
                assertThrows(RuntimeException.class, () -> adapter.save(scenario.user()));
            } else {
                when(jpaUserRepository.save(any(UserEntity.class))).thenAnswer(inv -> inv.getArgument(0));
                
                User result = adapter.save(scenario.user());
                
                assertNotNull(result);
                assertEquals(scenario.user().getEmail(), result.getEmail());
                verify(jpaUserRepository, times(1)).save(any(UserEntity.class));
            }
        }

        static Stream<SaveScenario> provideSaveScenarios() {
            User user = User.builder()
                    .email("save@test.com")
                    .name("Save User")
                    .role(Role.CUSTOMER)
                    .build();

            return Stream.of(
                new SaveScenario("CF: Salvar usuário com sucesso", user, false),
                new SaveScenario("FE: Erro de banco ao salvar", user, true)
            );
        }

        record SaveScenario(String description, User user, boolean shouldFail) {}
    }
}

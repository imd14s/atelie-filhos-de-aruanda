package com.atelie.ecommerce.infrastructure.persistence.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;

@ExtendWith(MockitoExtension.class)
@DisplayName("JpaUserRepositoryAdapter DDT Tests")
public class JpaUserRepositoryAdapterDDTTest {

    @Mock
    private JpaUserRepository jpaUserRepository;

    @InjectMocks
    private JpaUserRepositoryAdapter adapter;

    private Pageable pageable;

    @BeforeEach
    void setUp() {
        pageable = PageRequest.of(0, 10);
    }

    @ParameterizedTest
    @MethodSource("provideFindScenarios")
    @DisplayName("[CF/BC] FindByEmail")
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

    @ParameterizedTest
    @MethodSource("provideSaveScenarios")
    @DisplayName("[CF/FE] Save")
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
        User user = User.builder().email("save@test.com").name("Save User").role(Role.CUSTOMER).build();

        return Stream.of(
            new SaveScenario("CF: Salvar usuário com sucesso", user, false),
            new SaveScenario("FE: Erro de banco ao salvar", user, true)
        );
    }

    record SaveScenario(String description, User user, boolean shouldFail) {}

    @ParameterizedTest
    @MethodSource("provideDocumentScenarios")
    @DisplayName("[CF/BC/ER] FindByDocument")
    void findByDocument_Scenarios(DocumentScenario scenario) {
        if (scenario.found()) {
            UserEntity entity = createUserEntity(scenario.document(), scenario.documentType());
            when(jpaUserRepository.findByDocument(scenario.document())).thenReturn(Optional.of(entity));
        } else {
            when(jpaUserRepository.findByDocument(scenario.document())).thenReturn(Optional.empty());
        }

        Optional<User> result = adapter.findByDocument(scenario.document());

        if (scenario.found()) {
            assertTrue(result.isPresent());
            assertEquals(scenario.document(), result.get().getDocument());
        } else {
            assertTrue(result.isEmpty());
        }
    }

    static Stream<DocumentScenario> provideDocumentScenarios() {
        return Stream.of(
            new DocumentScenario("CF: Busca por CPF encontrada", "12345678901", "CPF", true),
            new DocumentScenario("CF: Busca por CNPJ encontrada", "12345678000199", "CNPJ", true),
            new DocumentScenario("BC: Documento não encontrado", "00000000000", "CPF", false),
            new DocumentScenario("ER: Documento nulo", null, "CPF", false)
        );
    }

    record DocumentScenario(String description, String document, String documentType, boolean found) {}

    @ParameterizedTest
    @MethodSource("provideActiveScenarios")
    @DisplayName("[CF/BC/ER] FindByActive")
    void findByActive_Scenarios(ActiveScenario scenario) {
        Page<UserEntity> page = scenario.found()
                ? new PageImpl<>(List.of(createActiveUserEntity(scenario.active())))
                : new PageImpl<>(List.of());
        when(jpaUserRepository.findByActive(scenario.active(), pageable)).thenReturn(page);

        Page<User> result = adapter.findByActive(scenario.active(), pageable);

        if (scenario.found()) {
            assertFalse(result.isEmpty());
            assertEquals(scenario.active(), result.getContent().get(0).getActive());
        } else {
            assertTrue(result.isEmpty());
        }
    }

    static Stream<ActiveScenario> provideActiveScenarios() {
        return Stream.of(
            new ActiveScenario("CF: Usuários ativos encontrados", true, true),
            new ActiveScenario("CF: Usuários inativos encontrados", false, true),
            new ActiveScenario("BC: Nenhum usuário com status", true, false)
        );
    }

    record ActiveScenario(String description, Boolean active, boolean found) {}

    private UserEntity createUserEntity(String document, String documentType) {
        UserEntity entity = new UserEntity();
        entity.setId(UUID.randomUUID());
        entity.setEmail("test@test.com");
        entity.setName("Test User");
        entity.setRole("CUSTOMER");
        entity.setDocument(document);
        entity.setDocumentType(documentType);
        entity.setActive(true);
        entity.setCreatedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());
        return entity;
    }

    private UserEntity createActiveUserEntity(Boolean active) {
        UserEntity entity = new UserEntity();
        entity.setId(UUID.randomUUID());
        entity.setEmail("test@test.com");
        entity.setName("Test User");
        entity.setRole("CUSTOMER");
        entity.setActive(active);
        entity.setCreatedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());
        return entity;
    }
}
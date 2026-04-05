package com.atelie.ecommerce.refinement;

import com.atelie.ecommerce.application.service.user.UserProfileService;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Cobertura de Branch Adicional (T19.26) - DDT")
class BranchCoverageDDTTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserProfileService userProfileService;

    @Nested
    @DisplayName("UserProfileService Logic (shouldUpdateField Branch)")
    class UserProfileBranch {

        @ParameterizedTest(name = "{0}")
        @MethodSource("provideUpdateFieldScenarios")
        void shouldUpdateField_Scenarios(UpdateFieldScenario scenario) {
            // Usando Reflection para testar método privado ou testando via método público que o usa
            boolean result = (boolean) ReflectionTestUtils.invokeMethod(userProfileService, "shouldUpdateField", scenario.current(), scenario.newValue());
            assertEquals(scenario.expected(), result, scenario.description());
        }

        static Stream<UpdateFieldScenario> provideUpdateFieldScenarios() {
            return Stream.of(
                new UpdateFieldScenario("CF: Atualizar quando atual é nulo", null, "new", true),
                new UpdateFieldScenario("CF: Atualizar quando atual é branco", "  ", "new", true),
                new UpdateFieldScenario("BC: Não atualizar quando já existe valor", "existing", "new", false),
                new UpdateFieldScenario("BC: Não atualizar quando novo é nulo", null, null, false),
                new UpdateFieldScenario("BC: Não atualizar quando novo é branco", null, " ", false),
                new UpdateFieldScenario("BC: Não atualizar quando ambos nulos", null, null, false)
            );
        }

        record UpdateFieldScenario(String description, String current, String newValue, boolean expected) {}
    }

    @Nested
    @DisplayName("UserProfileService updateProfileIfMissing (Full Branch)")
    class UpdateProfileIfMissingBranch {

        @ParameterizedTest(name = "{0}")
        @MethodSource("provideProfileMissingScenarios")
        void updateProfileIfMissing_Scenarios(MissingScenario scenario) {
            UUID userId = UUID.randomUUID();
            User user = User.builder()
                    .document(scenario.initialDoc())
                    .documentType(scenario.initialType())
                    .cellphone(scenario.initialPhone())
                    .build();

            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            if (scenario.shouldSave()) {
                when(userRepository.save(any(User.class))).thenReturn(user);
            }

            userProfileService.updateProfileIfMissing(userId, scenario.newDoc(), scenario.newType(), scenario.newPhone());

            if (scenario.shouldSave()) {
                verify(userRepository, times(1)).save(any(User.class));
            } else {
                verify(userRepository, never()).save(any(User.class));
            }
        }

        static Stream<MissingScenario> provideProfileMissingScenarios() {
            return Stream.of(
                new MissingScenario("CF: Atualiza todos vazios", null, null, null, "123", "CPF", "999", true),
                new MissingScenario("BC: Não atualiza se já tem valor", "123", "CPF", "999", "456", "RG", "888", false),
                new MissingScenario("BC: Atualiza apenas telefone faltando", "123", "CPF", null, "123", "CPF", "999", true),
                new MissingScenario("BC: Não atualiza se novo for nulo", null, null, null, null, null, null, false)
            );
        }

        record MissingScenario(String description, String initialDoc, String initialType, String initialPhone, 
                               String newDoc, String newType, String newPhone, boolean shouldSave) {}
    }
}

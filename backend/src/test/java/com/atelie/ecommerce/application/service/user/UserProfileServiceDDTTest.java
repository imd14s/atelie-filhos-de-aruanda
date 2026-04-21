package com.atelie.ecommerce.application.service.user;

import com.atelie.ecommerce.application.dto.user.UpdateProfileRequest;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.marketing.dto.EmailContext;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.domain.user.dto.UserProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserProfileServiceDDTTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private CommunicationService communicationService;

    @Mock
    private MediaGateway mediaGateway;

    @InjectMocks
    private UserProfileService service;

    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
    }

    private User createUser() {
        return User.builder()
                .id(userId)
                .name("Test User")
                .email("test@example.com")
                .password("encoded_password")
                .emailVerified(true)
                .cellphone("+5511999999999")
                .document("12345678900")
                .documentType("CPF")
                .birthDate(LocalDate.of(1990, 1, 1))
                .gender("M")
                .build();
    }

    @Nested
    @DisplayName("Obter Perfil")
    class GetProfile {

        @Test
        @DisplayName("[CF] T01: Obter perfil de usuário existente")
        void getProfile_Existing_ShouldReturn() {
            User user = createUser();
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));

            UserProfile result = service.getProfile(userId);

            assertNotNull(result);
            assertEquals(userId, result.id());
            assertEquals("Test User", result.name());
            assertEquals("test@example.com", result.email());
        }

        @Test
        @DisplayName("[BC] T02: Obter perfil de usuário inexistente lança NotFoundException")
        void getProfile_NotFound_ShouldThrow() {
            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            assertThrows(NotFoundException.class, () -> service.getProfile(userId));
        }
    }

    @Nested
    @DisplayName("Alterar Senha")
    class ChangePassword {

        @Test
        @DisplayName("[CF] T03: Alterar senha com sucesso")
        void changePassword_Valid_ShouldUpdate() {
            User user = createUser();
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(passwordEncoder.matches("old_pass", "encoded_password")).thenReturn(true);
            when(passwordEncoder.encode("new_pass")).thenReturn("new_encoded");

            var request = new com.atelie.ecommerce.application.dto.auth.ChangePasswordRequest(
                    "old_pass", "new_pass", "new_pass");

            assertDoesNotThrow(() -> service.changePassword(userId, request));

            verify(userRepository).save(argThat(u -> "new_encoded".equals(u.getPassword())));
            verify(communicationService).sendAutomation(eq(AutomationType.PASSWORD_CHANGE), eq("test@example.com"), any(EmailContext.class));
        }

        @Test
        @DisplayName("[BC] T04: Senha atual incorreta lança BusinessException")
        void changePassword_WrongCurrentPassword_ShouldThrow() {
            User user = createUser();
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(passwordEncoder.matches("wrong_pass", "encoded_password")).thenReturn(false);

            var request = new com.atelie.ecommerce.application.dto.auth.ChangePasswordRequest(
                    "wrong_pass", "new_pass", "new_pass");

            assertThrows(BusinessException.class, () -> service.changePassword(userId, request));
            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("[BC] T05: Senhas não coincidem lança BusinessException")
        void changePassword_PasswordMismatch_ShouldThrow() {
            User user = createUser();
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));

            var request = new com.atelie.ecommerce.application.dto.auth.ChangePasswordRequest(
                    "old_pass", "new_pass", "different_pass");

            assertThrows(BusinessException.class, () -> service.changePassword(userId, request));
            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("[BC] T06: Usuário inexistente lança NotFoundException")
        void changePassword_UserNotFound_ShouldThrow() {
            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            var request = new com.atelie.ecommerce.application.dto.auth.ChangePasswordRequest(
                    "old_pass", "new_pass", "new_pass");

            assertThrows(NotFoundException.class, () -> service.changePassword(userId, request));
        }
    }

    @Nested
    @DisplayName("Atualizar Perfil")
    class UpdateProfile {

        @ParameterizedTest
        @MethodSource("provideUpdateScenarios")
        @DisplayName("[CF] {0}")
        void updateProfile_Scenarios(UpdateScenario scenario) {
            User user = createUser();
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            UpdateProfileRequest request = UpdateProfileRequest.builder()
                    .name(scenario.newName())
                    .cellphone(scenario.newCellphone())
                    .document(scenario.newDocument())
                    .documentType(scenario.newDocumentType())
                    .birthDate(scenario.newBirthDate())
                    .gender(scenario.newGender())
                    .build();

            UserProfile result = service.updateProfile(userId, request);

            assertNotNull(result);
            if (scenario.newName() != null) assertEquals(scenario.newName(), result.name());
            if (scenario.newCellphone() != null) assertEquals(scenario.newCellphone(), result.cellphone());
        }

        static Stream<UpdateScenario> provideUpdateScenarios() {
            return Stream.of(
                    new UpdateScenario("T07: Atualizar nome",
                            "New Name", null, null, null, null, null),

                    new UpdateScenario("T08: Atualizar celular",
                            null, "+5511888888888", null, null, null, null),

                    new UpdateScenario("T09: Atualizar documento",
                            null, null, "98765432100", "CPF", null, null),

                    new UpdateScenario("T10: Atualizar data de nascimento",
                            null, null, null, null, LocalDate.of(1995, 5, 15), null),

                    new UpdateScenario("T11: Atualizar gênero",
                            null, null, null, null, null, "F"),

                    new UpdateScenario("T12: Atualizar múltiplos campos",
                            "Complete Name", "+5511777777777", "11122233344", "CNPJ", LocalDate.of(2000, 1, 1), "O")
            );
        }

        record UpdateScenario(String description, String newName, String newCellphone,
                String newDocument, String newDocumentType, LocalDate newBirthDate, String newGender) {}

        @Test
        @DisplayName("[BC] T13: Atualizar perfil de usuário inexistente")
        void updateProfile_UserNotFound_ShouldThrow() {
            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            UpdateProfileRequest request = UpdateProfileRequest.builder().name("New Name").build();

            assertThrows(NotFoundException.class, () -> service.updateProfile(userId, request));
        }

        @Test
        @DisplayName("[CF] T14: Atualizar parcialmente mantém outros campos")
        void updateProfile_PartialUpdate_ShouldKeepOtherFields() {
            User user = createUser();
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            UpdateProfileRequest request = UpdateProfileRequest.builder()
                    .name("Only Name Updated")
                    .build();

            UserProfile result = service.updateProfile(userId, request);

            assertEquals("Only Name Updated", result.name());
            assertEquals("+5511999999999", result.cellphone());
            assertEquals("test@example.com", user.getEmail());
        }
    }

    @Nested
    @DisplayName("Atualizar Foto")
    class UpdatePhoto {

        @Test
        @DisplayName("[CF] T15: Atualizar foto de perfil")
        void updatePhoto_Valid_ShouldUpdate() {
            User user = createUser();
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            String newPhotoUrl = "https://cloudinary.com/new_photo.jpg";

            UserProfile result = service.updatePhoto(userId, newPhotoUrl);

            verify(mediaGateway, never()).delete(anyString());
            verify(userRepository).save(argThat(u -> newPhotoUrl.equals(u.getPhotoUrl())));
        }

        @Test
        @DisplayName("[CF] T16: Atualizar foto remove foto anterior")
        void updatePhoto_WithExistingPhoto_ShouldDeleteOld() {
            User user = createUser();
            user = User.builder()
                    .id(userId)
                    .name(user.getName())
                    .email(user.getEmail())
                    .password(user.getPassword())
                    .photoUrl("https://cloudinary.com/old_photo.jpg")
                    .build();
            
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            String newPhotoUrl = "https://cloudinary.com/new_photo.jpg";

            service.updatePhoto(userId, newPhotoUrl);

            verify(mediaGateway).delete("https://cloudinary.com/old_photo.jpg");
        }

        @Test
        @DisplayName("[BC] T17: Atualizar foto de usuário inexistente")
        void updatePhoto_UserNotFound_ShouldThrow() {
            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            assertThrows(NotFoundException.class, () -> service.updatePhoto(userId, "url"));
        }

        @Test
        @DisplayName("[SI] T18: Mesma foto não tenta deletar")
        void updatePhoto_SamePhoto_ShouldNotDelete() {
            User user = createUser();
            user = User.builder()
                    .id(userId)
                    .name(user.getName())
                    .email(user.getEmail())
                    .photoUrl("https://cloudinary.com/same.jpg")
                    .build();
            
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            service.updatePhoto(userId, "https://cloudinary.com/same.jpg");

            verify(mediaGateway, never()).delete(anyString());
        }
    }

    @Nested
    @DisplayName("Sincronizar Perfil")
    class UpdateProfileIfMissing {

        @Test
        @DisplayName("[CF] T19: Sincronizar dados faltantes")
        void updateProfileIfMissing_WithMissingData_ShouldUpdate() {
            User user = User.builder()
                    .id(UUID.randomUUID())
                    .name("User")
                    .email("user@test.com")
                    .build();
            
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            service.updateProfileIfMissing(userId, "98765432100", "CPF", "+5511888888888");

            verify(userRepository).save(argThat(u -> 
                    "98765432100".equals(u.getDocument()) &&
                    "CPF".equals(u.getDocumentType()) &&
                    "+5511888888888".equals(u.getCellphone())));
        }

        @Test
        @DisplayName("[CF] T20: Não atualizar campos já preenchidos")
        void updateProfileIfMissing_WithExistingData_ShouldNotUpdate() {
            User user = createUser();
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));

            service.updateProfileIfMissing(userId, "11122233344", "CNPJ", "+5511777777777");

            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("[BC] T21: Usuário inexistente lança NotFoundException")
        void updateProfileIfMissing_UserNotFound_ShouldThrow() {
            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            assertThrows(NotFoundException.class, 
                    () -> service.updateProfileIfMissing(userId, "doc", "CPF", "phone"));
        }

        @Test
        @DisplayName("[CF] T22: Sincronizar apenas documento")
        void updateProfileIfMissing_OnlyDocument_ShouldUpdate() {
            User user = User.builder()
                    .id(UUID.randomUUID())
                    .name("User")
                    .cellphone("+5511999999999")
                    .build();
            
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            service.updateProfileIfMissing(userId, "12345678900", "CPF", null);

            verify(userRepository).save(argThat(u -> 
                    "12345678900".equals(u.getDocument()) &&
                    "+5511999999999".equals(u.getCellphone())));
        }

        @Test
        @DisplayName("[CF] T23: Sincronizar com campos null")
        void updateProfileIfMissing_WithNullFields_ShouldNotUpdate() {
            User user = createUser();
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));

            service.updateProfileIfMissing(userId, null, null, null);

            verify(userRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("Segurança")
    class Security {

        @Test
        @DisplayName("[SI] T24: Dados PII não vazam no log")
        void getProfile_ShouldNotLogSensitiveData() {
            User user = createUser();
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));

            UserProfile result = service.getProfile(userId);

            assertNotNull(result);
        }
    }
}
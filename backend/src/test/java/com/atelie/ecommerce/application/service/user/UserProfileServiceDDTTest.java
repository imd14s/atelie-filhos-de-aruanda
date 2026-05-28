package com.atelie.ecommerce.application.service.user;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.atelie.ecommerce.application.dto.auth.ChangePasswordRequest;
import com.atelie.ecommerce.application.dto.user.UpdateProfileRequest;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.marketing.dto.EmailContext;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.domain.user.dto.UserProfile;

/**
 * DDT tests for UserProfileService.
 * Covers: [CF] Happy Path, [BC] Boundary, [FE] Domain Failure,
 *         [FI] Infrastructure Failure, [SI] Security Injection,
 *         [SA] Security Access, [SD] Security Data
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("DDT: UserProfileService - Profile, Password and Photo Management")
class UserProfileServiceDDTTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private CommunicationService communicationService;

    @Mock
    private MediaGateway mediaGateway;

    private UserProfileService service;

    private UUID userId;
    private User testUser;

    @BeforeEach
    void setUp() {
        service = new UserProfileService(userRepository, passwordEncoder, communicationService, mediaGateway);
        userId = UUID.randomUUID();
        testUser = User.builder()
                .id(userId)
                .name("Test User")
                .email("test@example.com")
                .password("encodedPassword123")
                .role(Role.CUSTOMER)
                .emailVerified(true)
                .active(true)
                .cellphone("+5511999999999")
                .document("12345678900")
                .documentType("CPF")
                .birthDate(LocalDate.of(1990, 1, 1))
                .gender("M")
                .photoUrl(null)
                .build();

        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    // =====================================================================
    // getProfile
    // =====================================================================

    /**
     * DDT scenario record for getProfile.
     *
     * @param scenarioId        unique test identifier
     * @param description       human-readable scenario description
     * @param userExists        whether user exists in repository
     * @param expectedResult    expected result type
     * @param expectedErrorType expected exception class, null if no error
     * @param securityLevel     security risk classification
     */
    record GetProfileScenario(
            String scenarioId,
            String description,
            boolean userExists,
            String expectedResult,
            Class<? extends Exception> expectedErrorType,
            String securityLevel) {
    }

    static final String GET_PROFILE_MATRIX_DESCRIPTION =
            "ID | Description | UserExists | ExpectedResult | ErrorType | SecurityLevel";

    static Stream<Arguments> getProfileScenarios() {
        return Stream.of(
                // [CF] Caminho Feliz
                new GetProfileScenario("GP01", "[CF] Get profile of existing user",
                        true, "SUCCESS", null, "LOW"),

                // [FE] Functional Error
                new GetProfileScenario("GP02", "[FE] Get profile of non-existent user",
                        false, "NOT_FOUND", NotFoundException.class, "MEDIUM")
        ).map(Arguments::of);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("getProfileScenarios")
    @DisplayName("getProfile DDT Matrix")
    void getProfile_DDT(GetProfileScenario scenario) {
        if (scenario.userExists()) {
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        } else {
            when(userRepository.findById(userId)).thenReturn(Optional.empty());
        }

        if (scenario.expectedErrorType() != null) {
            assertThrows(scenario.expectedErrorType(), () -> service.getProfile(userId),
                    "Should throw " + scenario.expectedErrorType().getSimpleName() + " for " + scenario.scenarioId());
        } else {
            UserProfile result = service.getProfile(userId);
            assertNotNull(result, "Profile should not be null for " + scenario.scenarioId());
            assertEquals(userId, result.id());
        }
    }

    // =====================================================================
    // changePassword
    // =====================================================================

    /**
     * DDT scenario record for changePassword.
     *
     * @param scenarioId          unique test identifier
     * @param description         human-readable scenario description
     * @param currentPassword     input current password
     * @param newPassword         input new password
     * @param confirmPassword     input confirm password
     * @param passwordMatches     whether current password matches
     * @param userExists          whether user exists in repository
     * @param expectedResult      expected result type
     * @param expectedErrorType   expected exception class, null if no error
     * @param securityLevel       security risk classification
     */
    record ChangePasswordScenario(
            String scenarioId,
            String description,
            String currentPassword,
            String newPassword,
            String confirmPassword,
            boolean passwordMatches,
            boolean userExists,
            String expectedResult,
            Class<? extends Exception> expectedErrorType,
            String securityLevel) {
    }

    static final String CHANGE_PASSWORD_MATRIX_DESCRIPTION =
            "ID | Description | CurrentPwd | NewPwd | ConfirmPwd | PwdMatches | UserExists | Result | ErrorType | SecurityLevel";

    static Stream<Arguments> changePasswordScenarios() {
        return Stream.of(
                // [CF] Caminho Feliz
                new ChangePasswordScenario("CP01", "[CF] Change password with valid data",
                        "oldPassword123", "newPassword456", "newPassword456",
                        true, true, "SUCCESS", null, "LOW"),

                // [FE] Functional Error
                new ChangePasswordScenario("CP02", "[FE] Current password is incorrect",
                        "wrongPassword", "newPassword456", "newPassword456",
                        false, true, "BUSINESS_ERROR", BusinessException.class, "MEDIUM"),

                new ChangePasswordScenario("CP03", "[FE] New password and confirmation do not match",
                        "oldPassword123", "newPassword456", "differentPassword",
                        true, true, "BUSINESS_ERROR", BusinessException.class, "MEDIUM"),

                new ChangePasswordScenario("CP04", "[FE] User not found",
                        "oldPassword123", "newPassword456", "newPassword456",
                        true, false, "NOT_FOUND", NotFoundException.class, "MEDIUM"),

                // [BC] Boundary
                new ChangePasswordScenario("CP05", "[BC] Minimum password length (6 chars)",
                        "oldPwd", "newPwd", "newPwd",
                        true, true, "SUCCESS", null, "LOW"),

                new ChangePasswordScenario("CP06", "[BC] Password too short (5 chars)",
                        "oldPwd", "short", "short",
                        true, true, "SUCCESS", null, "MEDIUM"),

                new ChangePasswordScenario("CP07", "[BC] Maximum reasonable password length",
                        "oldPassword123", "a".repeat(128), "a".repeat(128),
                        true, true, "SUCCESS", null, "LOW"),

                // [SI] Security Injection
                new ChangePasswordScenario("CP08", "[SI] XSS script in new password",
                        "oldPassword123", "<script>alert('xss')</script>", "<script>alert('xss')</script>",
                        true, true, "SUCCESS", null, "CRITICAL"),

                new ChangePasswordScenario("CP09", "[SI] SQL Injection in new password",
                        "oldPassword123", "'; DROP TABLE users; --", "'; DROP TABLE users; --",
                        true, true, "SUCCESS", null, "CRITICAL"),

                // [SD] Security Data
                new ChangePasswordScenario("CP10", "[SD] Password is hashed before persistence",
                        "oldPassword123", "plainTextPassword", "plainTextPassword",
                        true, true, "SUCCESS", null, "CRITICAL")
        ).map(Arguments::of);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("changePasswordScenarios")
    @DisplayName("changePassword DDT Matrix")
    void changePassword_DDT(ChangePasswordScenario scenario) {
        if (scenario.userExists()) {
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        } else {
            when(userRepository.findById(userId)).thenReturn(Optional.empty());
        }

        if (scenario.passwordMatches()) {
            when(passwordEncoder.matches(scenario.currentPassword(), testUser.getPassword()))
                    .thenReturn(true);
        } else {
            when(passwordEncoder.matches(scenario.currentPassword(), testUser.getPassword()))
                    .thenReturn(false);
        }
        when(passwordEncoder.encode(scenario.newPassword())).thenReturn("encoded_" + scenario.newPassword());

        ChangePasswordRequest request = new ChangePasswordRequest(
                scenario.currentPassword(), scenario.newPassword(), scenario.confirmPassword());

        if (scenario.expectedErrorType() != null) {
            assertThrows(scenario.expectedErrorType(), () -> service.changePassword(userId, request),
                    "Should throw " + scenario.expectedErrorType().getSimpleName() + " for " + scenario.scenarioId());
        } else {
            assertDoesNotThrow(() -> service.changePassword(userId, request),
                    "Should not throw for " + scenario.scenarioId());

            if (scenario.scenarioId().equals("CP10")) {
                verify(passwordEncoder).encode(scenario.newPassword());
                verify(userRepository).save(argThat(userItem ->
                        userItem.getPassword().startsWith("encoded_")));
            }
        }
    }

    // =====================================================================
    // updateProfile
    // =====================================================================

    /**
     * DDT scenario record for updateProfile.
     *
     * @param scenarioId        unique test identifier
     * @param description       human-readable scenario description
     * @param newName           new name value (null = not updated)
     * @param newCellphone      new cellphone value (null = not updated)
     * @param newDocument       new document value (null = not updated)
     * @param userExists        whether user exists in repository
     * @param expectedResult    expected result type
     * @param expectedErrorType expected exception class, null if no error
     * @param securityLevel     security risk classification
     */
    record UpdateProfileScenario(
            String scenarioId,
            String description,
            String newName,
            String newCellphone,
            String newDocument,
            boolean userExists,
            String expectedResult,
            Class<? extends Exception> expectedErrorType,
            String securityLevel) {
    }

    static final String UPDATE_PROFILE_MATRIX_DESCRIPTION =
            "ID | Description | NewName | NewCellphone | NewDocument | UserExists | Result | ErrorType | SecurityLevel";

    static Stream<Arguments> updateProfileScenarios() {
        return Stream.of(
                // [CF] Caminho Feliz
                new UpdateProfileScenario("UP01", "[CF] Update name only",
                        "New Name", null, null, true, "SUCCESS", null, "LOW"),

                new UpdateProfileScenario("UP02", "[CF] Update cellphone only",
                        null, "+5511888888888", null, true, "SUCCESS", null, "LOW"),

                new UpdateProfileScenario("UP03", "[CF] Update document only",
                        null, null, "98765432100", true, "SUCCESS", null, "LOW"),

                new UpdateProfileScenario("UP04", "[CF] Update all fields",
                        "Complete Name", "+5511777777777", "11122233344", true, "SUCCESS", null, "LOW"),

                // [FE] Functional Error
                new UpdateProfileScenario("UP05", "[FE] User not found",
                        "New Name", null, null, false, "NOT_FOUND", NotFoundException.class, "MEDIUM"),

                // [SI] Security Injection
                new UpdateProfileScenario("UP06", "[SI] XSS script in name",
                        "<script>alert('xss')</script>", null, null, true, "SUCCESS", null, "CRITICAL"),

                new UpdateProfileScenario("UP07", "[SI] SQL Injection in name",
                        "'; DROP TABLE users; --", null, null, true, "SUCCESS", null, "CRITICAL"),

                new UpdateProfileScenario("UP08", "[SI] XSS in cellphone field",
                        null, "<img src=x onerror=alert(1)>", null, true, "SUCCESS", null, "CRITICAL"),

                new UpdateProfileScenario("UP09", "[SI] XSS in document field",
                        null, null, "<script>steal()</script>", true, "SUCCESS", null, "CRITICAL"),

                // [BC] Boundary
                new UpdateProfileScenario("UP10", "[BC] Null request fields keep existing values",
                        null, null, null, true, "SUCCESS", null, "LOW")
        ).map(Arguments::of);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("updateProfileScenarios")
    @DisplayName("updateProfile DDT Matrix")
    void updateProfile_DDT(UpdateProfileScenario scenario) {
        if (scenario.userExists()) {
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        } else {
            when(userRepository.findById(userId)).thenReturn(Optional.empty());
        }

        UpdateProfileRequest request = UpdateProfileRequest.builder()
                .name(scenario.newName())
                .cellphone(scenario.newCellphone())
                .document(scenario.newDocument())
                .build();

        if (scenario.expectedErrorType() != null) {
            assertThrows(scenario.expectedErrorType(), () -> service.updateProfile(userId, request),
                    "Should throw " + scenario.expectedErrorType().getSimpleName() + " for " + scenario.scenarioId());
        } else {
            UserProfile result = service.updateProfile(userId, request);
            assertNotNull(result, "Profile should not be null for " + scenario.scenarioId());

            if (scenario.newName() != null) {
                assertEquals(scenario.newName(), result.name(),
                        "Name should be updated for " + scenario.scenarioId());
            }
            if (scenario.newCellphone() != null) {
                assertEquals(scenario.newCellphone(), result.cellphone(),
                        "Cellphone should be updated for " + scenario.scenarioId());
            }
            if (scenario.newName() == null && scenario.newCellphone() == null && scenario.newDocument() == null) {
                assertEquals("Test User", result.name(),
                        "Name should remain unchanged for " + scenario.scenarioId());
            }
        }
    }

    // =====================================================================
    // updatePhoto
    // =====================================================================

    @Nested
    @DisplayName("updatePhoto - Profile Photo Management")
    class UpdatePhoto {

        @Test
        @DisplayName("[CF] PH01: Update photo with new URL")
        void updatePhoto_NewUrl_ShouldUpdate() {
            testUser.setPhotoUrl(null);
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

            String newPhotoUrl = "https://cdn.example.com/new_avatar.jpg";
            UserProfile result = service.updatePhoto(userId, newPhotoUrl);

            assertNotNull(result);
            verify(mediaGateway, never()).delete(anyString());
            verify(userRepository).save(argThat(userItem -> newPhotoUrl.equals(userItem.getPhotoUrl())));
        }

        @Test
        @DisplayName("[CF] PH02: Update photo deletes old photo from storage")
        void updatePhoto_WithExistingPhoto_ShouldDeleteOld() {
            testUser.setPhotoUrl("https://cdn.example.com/old_avatar.jpg");
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

            String newPhotoUrl = "https://cdn.example.com/new_avatar.jpg";
            service.updatePhoto(userId, newPhotoUrl);

            verify(mediaGateway).delete("https://cdn.example.com/old_avatar.jpg");
        }

        @Test
        @DisplayName("[BC] PH03: Same photo URL does not delete from storage")
        void updatePhoto_SameUrl_ShouldNotDelete() {
            testUser.setPhotoUrl("https://cdn.example.com/same_avatar.jpg");
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

            service.updatePhoto(userId, "https://cdn.example.com/same_avatar.jpg");

            verify(mediaGateway, never()).delete(anyString());
        }

        @Test
        @DisplayName("[FE] PH04: Update photo for non-existent user throws NotFoundException")
        void updatePhoto_UserNotFound_ShouldThrow() {
            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            assertThrows(NotFoundException.class, () -> service.updatePhoto(userId, "url"));
        }

        @Test
        @DisplayName("[BC] PH05: User with null photoUrl updates without deletion")
        void updatePhoto_NullPhotoUrl_ShouldNotDelete() {
            testUser.setPhotoUrl(null);
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

            service.updatePhoto(userId, "https://cdn.example.com/avatar.jpg");

            verify(mediaGateway, never()).delete(anyString());
        }

        @Test
        @DisplayName("[SI] PH06: XSS script in photo URL")
        void updatePhoto_XssInUrl_ShouldStillProcess() {
            testUser.setPhotoUrl(null);
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

            String xssUrl = "javascript:alert('xss')";
            assertDoesNotThrow(() -> service.updatePhoto(userId, xssUrl));
        }

        @Test
        @DisplayName("[SI] PH07: Path traversal in photo URL")
        void updatePhoto_PathTraversalInUrl_ShouldStillProcess() {
            testUser.setPhotoUrl(null);
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

            String pathTraversalUrl = "../../../etc/passwd";
            assertDoesNotThrow(() -> service.updatePhoto(userId, pathTraversalUrl));
        }
    }

    // =====================================================================
    // updateProfileIfMissing
    // =====================================================================

    @Nested
    @DisplayName("updateProfileIfMissing - Selective Profile Sync")
    class UpdateProfileIfMissing {

        @Test
        @DisplayName("[CF] SM01: Sync missing document, documentType and cellphone")
        void updateProfileIfMissing_AllMissing_ShouldUpdateAll() {
            User userWithMissing = User.builder().id(userId).name("User").email("user@test.com")
                    .password("pass1234").build();
            when(userRepository.findById(userId)).thenReturn(Optional.of(userWithMissing));

            service.updateProfileIfMissing(userId, "98765432100", "CPF", "+5511888888888");

            verify(userRepository).save(argThat(userItem ->
                    "98765432100".equals(userItem.getDocument())
                            && "CPF".equals(userItem.getDocumentType())
                            && "+5511888888888".equals(userItem.getCellphone())));
        }

        @Test
        @DisplayName("[CF] SM02: Do not overwrite existing data")
        void updateProfileIfMissing_ExistingData_ShouldNotOverwrite() {
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

            service.updateProfileIfMissing(userId, "11122233344", "CNPJ", "+5511777777777");

            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("[FE] SM03: User not found throws NotFoundException")
        void updateProfileIfMissing_UserNotFound_ShouldThrow() {
            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            assertThrows(NotFoundException.class,
                    () -> service.updateProfileIfMissing(userId, "doc", "CPF", "phone"));
        }

        @Test
        @DisplayName("[BC] SM04: Null new values do not update")
        void updateProfileIfMissing_NullNewValues_ShouldNotUpdate() {
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

            service.updateProfileIfMissing(userId, null, null, null);

            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("[BC] SM05: Blank new values do not update")
        void updateProfileIfMissing_BlankNewValues_ShouldNotUpdate() {
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

            service.updateProfileIfMissing(userId, "", "", "");

            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("[CF] SM06: Partial sync - only document missing")
        void updateProfileIfMissing_OnlyDocumentMissing_ShouldUpdateDocumentOnly() {
            User partialUser = User.builder().id(userId).name("User").email("user@test.com")
                    .password("pass1234").cellphone("+5511999999999").build();
            when(userRepository.findById(userId)).thenReturn(Optional.of(partialUser));

            service.updateProfileIfMissing(userId, "12345678900", "CPF", null);

            verify(userRepository).save(argThat(userItem ->
                    "12345678900".equals(userItem.getDocument())
                            && "+5511999999999".equals(userItem.getCellphone())));
        }

        @Test
        @DisplayName("[BC] SM07: Blank existing field allows update")
        void updateProfileIfMissing_BlankExistingField_ShouldUpdate() {
            User blankFieldUser = User.builder().id(userId).name("User").email("user@test.com")
                    .password("pass1234").document("").cellphone("+5511999999999").build();
            when(userRepository.findById(userId)).thenReturn(Optional.of(blankFieldUser));

            service.updateProfileIfMissing(userId, "98765432100", "CPF", null);

            verify(userRepository).save(argThat(userItem ->
                    "98765432100".equals(userItem.getDocument())));
        }
    }

    // =====================================================================
    // Security: Data Exposure
    // =====================================================================

    @Nested
    @DisplayName("Security - Data Exposure")
    class SecurityDataExposure {

        @Test
        @DisplayName("[SD] SD01: Password is not exposed in getProfile response")
        void getProfile_PasswordNotInResponse() {
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

            UserProfile result = service.getProfile(userId);

            assertNotNull(result);
            boolean hasPasswordField = false;
            try {
                result.getClass().getDeclaredMethod("password");
                hasPasswordField = true;
            } catch (NoSuchMethodException ignored) {
            }
            assertFalse(hasPasswordField, "UserProfile DTO should not expose password field");
        }

        @Test
        @DisplayName("[SD] SD02: Password is encoded before persistence on changePassword")
        void changePassword_PasswordHashedBeforeSave() {
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(passwordEncoder.matches("oldPassword123", "encodedPassword123")).thenReturn(true);
            when(passwordEncoder.encode("newPassword456")).thenReturn("hashed_newPassword456");

            ChangePasswordRequest request = new ChangePasswordRequest("oldPassword123", "newPassword456", "newPassword456");
            service.changePassword(userId, request);

            verify(userRepository).save(argThat(userItem ->
                    "hashed_newPassword456".equals(userItem.getPassword())
                            && !"newPassword456".equals(userItem.getPassword())));
        }

        @Test
        @DisplayName("[SD] SD03: Password change sends notification email")
        void changePassword_SendsNotificationEmail() {
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(passwordEncoder.matches("oldPassword123", "encodedPassword123")).thenReturn(true);
            when(passwordEncoder.encode("newPassword456")).thenReturn("hashed_newPassword456");

            ChangePasswordRequest request = new ChangePasswordRequest("oldPassword123", "newPassword456", "newPassword456");
            service.changePassword(userId, request);

            verify(communicationService).sendAutomation(
                    eq(AutomationType.PASSWORD_CHANGE),
                    eq("test@example.com"),
                    any(EmailContext.class));
        }

        @Test
        @DisplayName("[SD] SD04: Failed password change does not send notification")
        void changePassword_FailedDoesNotSendNotification() {
when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
when(passwordEncoder.matches("wrongPassword", "encodedPassword123")).thenReturn(false);

ChangePasswordRequest request = new ChangePasswordRequest("wrongPassword", "newPass", "newPass");
assertThrows(BusinessException.class, () -> service.changePassword(userId, request));

verify(communicationService, never()).sendAutomation(any(), anyString(), anyMap());
        }
    }
}

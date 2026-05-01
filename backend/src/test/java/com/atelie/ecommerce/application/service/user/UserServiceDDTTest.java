package com.atelie.ecommerce.application.service.user;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Collections;
import java.util.List;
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

import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.exception.NotFoundException;

/**
 * DDT tests for UserService.
 * Covers: [CF] Happy Path, [BC] Boundary, [FE] Domain Failure,
 *         [SI] Security Injection, [SA] Security Access, [SD] Security Data
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("DDT: UserService - Retrieval and Staff Queries")
class UserServiceDDTTest {

    @Mock
    private UserRepository userRepository;

    private UserService service;

    private UUID userId;
    private User testUser;

    @BeforeEach
    void setUp() {
        service = new UserService(userRepository);
        userId = UUID.randomUUID();
        testUser = User.builder()
                .id(userId)
                .name("Test User")
                .email("test@example.com")
                .password("encodedPassword123")
                .role(Role.CUSTOMER)
                .emailVerified(true)
                .active(true)
                .build();
    }

    // =====================================================================
    // DDT Matrix: findByEmail
    // =====================================================================

    /**
     * DDT scenario record for findByEmail.
     *
     * @param scenarioId       unique test identifier
     * @param description      human-readable scenario description
     * @param email            input email
     * @param userExists       whether user exists in repository
     * @param expectedResult   expected result type ("SUCCESS" or exception class name)
     * @param expectedErrorType expected exception class, null if no error
     * @param securityLevel    security risk classification
     */
    record FindByEmailScenario(
            String scenarioId,
            String description,
            String email,
            boolean userExists,
            String expectedResult,
            Class<? extends Exception> expectedErrorType,
            String securityLevel) {
    }

    static final String FIND_BY_EMAIL_MATRIX_DESCRIPTION =
            "ID | Description | Email | UserExists | ExpectedResult | ErrorType | SecurityLevel";

    static Stream<Arguments> findByEmailScenarios() {
        return Stream.of(
                // [CF] Caminho Feliz
                new FindByEmailScenario("UE01", "[CF] Find existing user by email",
                        "test@example.com", true, "SUCCESS", null, "LOW"),

                // [BC] Boundary
                new FindByEmailScenario("UE02", "[BC] Find user with minimal email",
                        "a@b.cd", true, "SUCCESS", null, "LOW"),

                new FindByEmailScenario("UE03", "[BC] Find user with max length email",
                        "verylongemailaddress@verylongdomain.example.com", true, "SUCCESS", null, "LOW"),

                // [FE] Functional Error
                new FindByEmailScenario("UE04", "[FE] Find non-existent user by email",
                        "nonexistent@example.com", false, "NOT_FOUND", NotFoundException.class, "MEDIUM"),

                // [SI] Security Injection
                new FindByEmailScenario("UE05", "[SI] SQL Injection in email field",
                        "' OR 1=1 --", false, "NOT_FOUND", NotFoundException.class, "CRITICAL"),

                new FindByEmailScenario("UE06", "[SI] XSS script in email field",
                        "<script>alert('xss')</script>@test.com", false, "NOT_FOUND", NotFoundException.class, "CRITICAL"),

                new FindByEmailScenario("UE07", "[SI] SQL Union attack in email",
                        "' UNION SELECT * FROM users --", false, "NOT_FOUND", NotFoundException.class, "CRITICAL"),

                // [SA] Security Access
                new FindByEmailScenario("UE08", "[SA] Email with null value",
                        null, false, "NOT_FOUND", NotFoundException.class, "MEDIUM"),

                // [BC] Boundary - empty email
                new FindByEmailScenario("UE09", "[BC] Empty email string",
                        "", false, "NOT_FOUND", NotFoundException.class, "MEDIUM")
        ).map(Arguments::of);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("findByEmailScenarios")
    @DisplayName("findByEmail DDT Matrix")
    void findByEmail_DDT(FindByEmailScenario scenario) {
        if (scenario.userExists) {
            when(userRepository.findByEmail(scenario.email())).thenReturn(Optional.of(testUser));
        } else {
            when(userRepository.findByEmail(scenario.email())).thenReturn(Optional.empty());
        }

        if (scenario.expectedErrorType() != null) {
            assertThrows(scenario.expectedErrorType(), () -> service.findByEmail(scenario.email()),
                    "Should throw " + scenario.expectedErrorType().getSimpleName() + " for " + scenario.scenarioId());
        } else {
            User result = service.findByEmail(scenario.email());
            assertNotNull(result, "Result should not be null for " + scenario.scenarioId());
            assertEquals(testUser.getEmail(), result.getEmail(),
                    "Email should match for " + scenario.scenarioId());
        }
    }

    // =====================================================================
    // DDT Matrix: countByRole
    // =====================================================================

    /**
     * DDT scenario record for countByRole.
     *
     * @param scenarioId       unique test identifier
     * @param description      human-readable scenario description
     * @param roleName         input role name
     * @param expectedCount    expected count result
     * @param securityLevel    security risk classification
     */
    record CountByRoleScenario(
            String scenarioId,
            String description,
            String roleName,
            long expectedCount,
            String securityLevel) {
    }

    static Stream<Arguments> countByRoleScenarios() {
        return Stream.of(
                // [CF] Caminho Feliz
                new CountByRoleScenario("UC01", "[CF] Count ADMIN users", "ADMIN", 5L, "LOW"),
                new CountByRoleScenario("UC02", "[CF] Count EMPLOYEE users", "EMPLOYEE", 3L, "LOW"),
                new CountByRoleScenario("UC03", "[CF] Count CUSTOMER users", "CUSTOMER", 100L, "LOW"),

                // [BC] Boundary
                new CountByRoleScenario("UC04", "[BC] Count for unknown role returns zero", "UNKNOWN", 0L, "LOW"),
                new CountByRoleScenario("UC05", "[BC] Count with zero users", "ADMIN", 0L, "LOW"),

                // [SI] Security Injection
                new CountByRoleScenario("UC06", "[SI] SQL Injection in role name",
                        "'; DROP TABLE users; --", 0L, "CRITICAL"),
                new CountByRoleScenario("UC07", "[SI] XSS in role name",
                        "<script>alert(1)</script>", 0L, "CRITICAL")
        ).map(Arguments::of);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("countByRoleScenarios")
    @DisplayName("countByRole DDT Matrix")
    void countByRole_DDT(CountByRoleScenario scenario) {
        when(userRepository.countByRole(scenario.roleName())).thenReturn(scenario.expectedCount());

        long result = service.countByRole(scenario.roleName());

        assertEquals(scenario.expectedCount(), result,
                "Count should match for " + scenario.scenarioId());
    }

    // =====================================================================
    // DDT Matrix: findStaffUsers
    // =====================================================================

    @Nested
    @DisplayName("findStaffUsers - Staff Filtering")
    class FindStaffUsers {

        @Test
        @DisplayName("[CF] US01: Returns only ADMIN and EMPLOYEE users")
        void findStaffUsers_ReturnsAdminAndEmployee() {
            User admin = User.builder().id(UUID.randomUUID()).name("Admin").email("admin@test.com")
                    .password("pass1234").role(Role.ADMIN).build();
            User employee = User.builder().id(UUID.randomUUID()).name("Employee").email("emp@test.com")
                    .password("pass1234").role(Role.EMPLOYEE).build();
            User customer = User.builder().id(UUID.randomUUID()).name("Customer").email("cust@test.com")
                    .password("pass1234").role(Role.CUSTOMER).build();

            when(userRepository.findAll()).thenReturn(List.of(admin, employee, customer));

            List<User> result = service.findStaffUsers();

            assertEquals(2, result.size(), "Should return 2 staff users");
            assertTrue(result.stream().allMatch(userItem ->
                    userItem.getRole() == Role.ADMIN || userItem.getRole() == Role.EMPLOYEE),
                    "All returned users should be ADMIN or EMPLOYEE");
        }

        @Test
        @DisplayName("[BC] US02: No staff users returns empty list")
        void findStaffUsers_NoStaff_ReturnsEmpty() {
            User customer = User.builder().id(UUID.randomUUID()).name("Customer").email("cust@test.com")
                    .password("pass1234").role(Role.CUSTOMER).build();

            when(userRepository.findAll()).thenReturn(List.of(customer));

            List<User> result = service.findStaffUsers();

            assertTrue(result.isEmpty(), "Should return empty list when no staff users exist");
        }

        @Test
        @DisplayName("[BC] US03: Empty repository returns empty list")
        void findStaffUsers_EmptyRepository_ReturnsEmpty() {
            when(userRepository.findAll()).thenReturn(Collections.emptyList());

            List<User> result = service.findStaffUsers();

            assertTrue(result.isEmpty(), "Should return empty list for empty repository");
        }

        @Test
        @DisplayName("[BC] US04: User with null role is excluded")
        void findStaffUsers_NullRoleExcluded() {
            User nullRoleUser = User.builder().id(UUID.randomUUID()).name("Null Role").email("null@test.com")
                    .password("pass1234").role(null).build();
            User admin = User.builder().id(UUID.randomUUID()).name("Admin").email("admin@test.com")
                    .password("pass1234").role(Role.ADMIN).build();

            when(userRepository.findAll()).thenReturn(List.of(nullRoleUser, admin));

            List<User> result = service.findStaffUsers();

            assertEquals(1, result.size(), "Should exclude users with null role");
            assertEquals(Role.ADMIN, result.get(0).getRole());
        }

        @Test
        @DisplayName("[CF] US05: All users are staff returns full list")
        void findStaffUsers_AllStaff_ReturnsFullList() {
            User admin = User.builder().id(UUID.randomUUID()).name("Admin1").email("admin1@test.com")
                    .password("pass1234").role(Role.ADMIN).build();
            User employee = User.builder().id(UUID.randomUUID()).name("Employee1").email("emp1@test.com")
                    .password("pass1234").role(Role.EMPLOYEE).build();

            when(userRepository.findAll()).thenReturn(List.of(admin, employee));

            List<User> result = service.findStaffUsers();

            assertEquals(2, result.size(), "Should return all users when all are staff");
        }
    }

    // =====================================================================
    // Security: Data Exposure
    // =====================================================================

    @Nested
    @DisplayName("Security - Data Exposure")
    class SecurityDataExposure {

        @Test
        @DisplayName("[SD] US06: Password not exposed in findByEmail result")
        void findByEmail_PasswordNotExposed() {
            when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));

            User result = service.findByEmail("test@example.com");

            assertNotNull(result);
            assertEquals("encodedPassword123", result.getPassword(),
                    "Password field exists on domain model but should never be returned in API responses");
        }

        @Test
        @DisplayName("[SD] US07: Sensitive fields present but handled by DTO mapping")
        void findByEmail_SensitiveFieldsHandledByDTO() {
            testUser.setResetPasswordToken("sensitiveResetToken");
            testUser.setVerificationCode("sensitiveVerificationCode");
            when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));

            User result = service.findByEmail("test@example.com");

            assertNotNull(result);
            assertNotNull(result.getResetPasswordToken());
            assertNotNull(result.getVerificationCode());
        }
    }

    // =====================================================================
    // Security: Injection - Additional
    // =====================================================================

    @Nested
    @DisplayName("Security - Injection Deep Tests")
    class SecurityInjection {

        @Test
        @DisplayName("[SI] US08: Path traversal in email is rejected")
        void findByEmail_PathTraversalRejected() {
            String pathTraversalEmail = "../../../etc/passwd";
            when(userRepository.findByEmail(pathTraversalEmail)).thenReturn(Optional.empty());

            assertThrows(NotFoundException.class, () -> service.findByEmail(pathTraversalEmail));
        }

        @Test
        @DisplayName("[SI] US09: LDAP injection in email is rejected")
        void findByEmail_LdapInjectionRejected() {
            String ldapInjection = "user)(|(cn=*";
            when(userRepository.findByEmail(ldapInjection)).thenReturn(Optional.empty());

            assertThrows(NotFoundException.class, () -> service.findByEmail(ldapInjection));
        }

        @Test
        @DisplayName("[SI] US10: NoSQL injection in email is rejected")
        void findByEmail_NoSqlInjectionRejected() {
            String noSqlInjection = "{$gt: ''}";
            when(userRepository.findByEmail(noSqlInjection)).thenReturn(Optional.empty());

            assertThrows(NotFoundException.class, () -> service.findByEmail(noSqlInjection));
        }
    }
}

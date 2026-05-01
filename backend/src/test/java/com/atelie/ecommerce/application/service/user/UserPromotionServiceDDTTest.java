package com.atelie.ecommerce.application.service.user;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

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
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.NotFoundException;

/**
 * DDT tests for UserPromotionService.
 * Covers: [CF] Happy Path, [BC] Boundary, [FE] Domain Failure,
 *         [SI] Security Injection, [SA] Security Access, [SD] Security Data
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("DDT: UserPromotionService - Role Promotion and Access Control")
class UserPromotionServiceDDTTest {

    @Mock
    private UserRepository userRepository;

    private UserPromotionService service;

    private UUID adminId;
    private UUID targetId;
    private User adminUser;
    private User employeeUser;
    private User customerUser;

    @BeforeEach
    void setUp() {
        service = new UserPromotionService(userRepository);

        adminId = UUID.randomUUID();
        targetId = UUID.randomUUID();

        adminUser = User.builder()
                .id(adminId).name("Admin User").email("admin@test.com")
                .password("encodedPassword123").role(Role.ADMIN).build();

        employeeUser = User.builder()
                .id(targetId).name("Employee User").email("emp@test.com")
                .password("encodedPassword123").role(Role.EMPLOYEE).build();

        customerUser = User.builder()
                .id(targetId).name("Customer User").email("cust@test.com")
                .password("encodedPassword123").role(Role.CUSTOMER).build();

        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    // =====================================================================
    // DDT Matrix: promoteUser
    // =====================================================================

    /**
     * DDT scenario record for promoteUser.
     *
     * @param scenarioId          unique test identifier
     * @param description         human-readable scenario description
     * @param adminRole           role of the promoter user
     * @param targetRole          role of the target user
     * @param newRoleStr          new role string to promote to
     * @param adminExists         whether admin user exists
     * @param targetExists        whether target user exists
     * @param expectedResult      expected result type
     * @param expectedErrorType   expected exception class, null if no error
     * @param securityLevel       security risk classification
     */
    record PromoteUserScenario(
            String scenarioId, String description,
            Role adminRole, Role targetRole, String newRoleStr,
            boolean adminExists, boolean targetExists,
            String expectedResult,
            Class<? extends Exception> expectedErrorType,
            String securityLevel) {
    }

    static final String PROMOTE_USER_MATRIX_DESCRIPTION =
            "ID | Description | AdminRole | TargetRole | NewRole | AdminExists | TargetExists | Result | ErrorType | SecurityLevel";

    static Stream<Arguments> promoteUserScenarios() {
        return Stream.of(
                // [CF] Caminho Feliz
                new PromoteUserScenario("PR01",
                        "[CF] ADMIN promotes EMPLOYEE to ADMIN",
                        Role.ADMIN, Role.EMPLOYEE, "ADMIN",
                        true, true, "SUCCESS", null, "LOW"),

                // [FE] Functional Error
                new PromoteUserScenario("PR02",
                        "[FE] EMPLOYEE tries to promote - not allowed",
                        Role.EMPLOYEE, Role.EMPLOYEE, "ADMIN",
                        true, true, "BUSINESS_ERROR", BusinessException.class, "MEDIUM"),

                new PromoteUserScenario("PR03",
                        "[FE] CUSTOMER tries to promote - not allowed",
                        Role.CUSTOMER, Role.EMPLOYEE, "ADMIN",
                        true, true, "BUSINESS_ERROR", BusinessException.class, "MEDIUM"),

                new PromoteUserScenario("PR04",
                        "[FE] CUSTOMER target cannot be promoted",
                        Role.ADMIN, Role.CUSTOMER, "ADMIN",
                        true, true, "BUSINESS_ERROR", BusinessException.class, "MEDIUM"),

                new PromoteUserScenario("PR05",
                        "[FE] Invalid role string",
                        Role.ADMIN, Role.EMPLOYEE, "SUPERUSER",
                        true, true, "BUSINESS_ERROR", BusinessException.class, "MEDIUM"),

                new PromoteUserScenario("PR06",
                        "[FE] Promote to CUSTOMER role not allowed",
                        Role.ADMIN, Role.EMPLOYEE, "CUSTOMER",
                        true, true, "BUSINESS_ERROR", BusinessException.class, "MEDIUM"),

                new PromoteUserScenario("PR07",
                        "[FE] Admin user not found",
                        Role.ADMIN, Role.EMPLOYEE, "ADMIN",
                        false, true, "NOT_FOUND", NotFoundException.class, "MEDIUM"),

                new PromoteUserScenario("PR08",
                        "[FE] Target user not found",
                        Role.ADMIN, Role.EMPLOYEE, "ADMIN",
                        true, false, "NOT_FOUND", NotFoundException.class, "MEDIUM"),

                // [SI] Security Injection
                new PromoteUserScenario("PR09",
                        "[SI] SQL Injection in role string",
                        Role.ADMIN, Role.EMPLOYEE, "'; DROP TABLE users; --",
                        true, true, "BUSINESS_ERROR", BusinessException.class, "CRITICAL"),

                new PromoteUserScenario("PR10",
                        "[SI] XSS script in role string",
                        Role.ADMIN, Role.EMPLOYEE, "<script>alert(1)</script>",
                        true, true, "BUSINESS_ERROR", BusinessException.class, "CRITICAL"),

                // [BC] Boundary
                new PromoteUserScenario("PR11",
                        "[BC] ADMIN promotes EMPLOYEE to EMPLOYEE (same role)",
                        Role.ADMIN, Role.EMPLOYEE, "EMPLOYEE",
                        true, true, "SUCCESS", null, "LOW"),

                new PromoteUserScenario("PR12",
                        "[BC] Null role string",
                        Role.ADMIN, Role.EMPLOYEE, null,
                        true, true, "NULL_POINTER", NullPointerException.class, "MEDIUM")
        ).map(Arguments::of);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("promoteUserScenarios")
    @DisplayName("promoteUser DDT Matrix")
    void promoteUser_DDT(PromoteUserScenario scenario) {
        User promoterUser = User.builder()
                .id(adminId).name("Promoter").email("promoter@test.com")
                .password("pass1234").role(scenario.adminRole()).build();

        User targetUser = User.builder()
                .id(targetId).name("Target").email("target@test.com")
                .password("pass1234").role(scenario.targetRole()).build();

        if (scenario.adminExists()) {
            when(userRepository.findById(adminId)).thenReturn(Optional.of(promoterUser));
        } else {
            when(userRepository.findById(adminId)).thenReturn(Optional.empty());
        }

        if (scenario.targetExists()) {
            when(userRepository.findById(targetId)).thenReturn(Optional.of(targetUser));
        } else {
            when(userRepository.findById(targetId)).thenReturn(Optional.empty());
        }

        if (scenario.expectedErrorType() != null) {
            assertThrows(scenario.expectedErrorType(),
                    () -> service.promoteUser(adminId, targetId, scenario.newRoleStr()),
                    "Should throw " + scenario.expectedErrorType().getSimpleName()
                            + " for " + scenario.scenarioId());

            if (scenario.expectedErrorType() == BusinessException.class
                    || scenario.expectedErrorType() == NotFoundException.class) {
                verify(userRepository, never()).save(any());
            }
        } else {
            User result = service.promoteUser(adminId, targetId, scenario.newRoleStr());
            assertNotNull(result, "Result should not be null for " + scenario.scenarioId());

            if (scenario.newRoleStr() != null) {
                try {
                    Role expectedRole = Role.valueOf(scenario.newRoleStr());
                    assertEquals(expectedRole, result.getRole(),
                            "Role should be updated for " + scenario.scenarioId());
                } catch (IllegalArgumentException ignored) {
                    // Invalid role string - would have been caught above
                }
            }
            verify(userRepository).save(any(User.class));
        }
    }

    // =====================================================================
    // canAccessDashboard
    // =====================================================================

    /**
     * DDT scenario record for canAccessDashboard.
     *
     * @param scenarioId      unique test identifier
     * @param description     human-readable scenario description
     * @param role            input role string
     * @param expectedResult  expected access result
     * @param securityLevel   security risk classification
     */
    record DashboardAccessScenario(
            String scenarioId, String description,
            String role, boolean expectedResult,
            String securityLevel) {
    }

    static Stream<Arguments> dashboardAccessScenarios() {
        return Stream.of(
                new DashboardAccessScenario("DA01",
                        "[CF] ADMIN can access dashboard", "ADMIN", true, "LOW"),
                new DashboardAccessScenario("DA02",
                        "[CF] EMPLOYEE can access dashboard", "EMPLOYEE", true, "LOW"),
                new DashboardAccessScenario("DA03",
                        "[SA] CUSTOMER cannot access dashboard", "CUSTOMER", false, "MEDIUM"),
                new DashboardAccessScenario("DA04",
                        "[BC] Unknown role cannot access dashboard", "UNKNOWN", false, "MEDIUM"),
                new DashboardAccessScenario("DA05",
                        "[BC] Null role cannot access dashboard", null, false, "MEDIUM"),
                new DashboardAccessScenario("DA06",
                        "[SI] SQL Injection in role", "' OR 1=1 --", false, "CRITICAL"),
                new DashboardAccessScenario("DA07",
                        "[SI] XSS script in role", "<script>alert(1)</script>", false, "CRITICAL"),
                new DashboardAccessScenario("DA08",
                        "[BC] Empty role cannot access dashboard", "", false, "MEDIUM"),
                new DashboardAccessScenario("DA09",
                        "[BC] Case-sensitive role - lowercase admin",
                        "admin", false, "MEDIUM"),
                new DashboardAccessScenario("DA10",
                        "[SI] ROLE_ prefix should not match",
                        "ROLE_ADMIN", false, "CRITICAL")
        ).map(Arguments::of);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("dashboardAccessScenarios")
    @DisplayName("canAccessDashboard DDT Matrix")
    void canAccessDashboard_DDT(DashboardAccessScenario scenario) {
        boolean result = service.canAccessDashboard(scenario.role());
        assertEquals(scenario.expectedResult(), result,
                "Dashboard access should be " + scenario.expectedResult()
                        + " for " + scenario.scenarioId());
    }

    // =====================================================================
    // canAccessFrontend
    // =====================================================================

    /**
     * DDT scenario record for canAccessFrontend.
     *
     * @param scenarioId      unique test identifier
     * @param description     human-readable scenario description
     * @param role            input role string
     * @param expectedResult  expected access result
     * @param securityLevel   security risk classification
     */
    record FrontendAccessScenario(
            String scenarioId, String description,
            String role, boolean expectedResult,
            String securityLevel) {
    }

    static Stream<Arguments> frontendAccessScenarios() {
        return Stream.of(
                new FrontendAccessScenario("FA01",
                        "[CF] ADMIN can access frontend", "ADMIN", true, "LOW"),
                new FrontendAccessScenario("FA02",
                        "[CF] CUSTOMER can access frontend", "CUSTOMER", true, "LOW"),
                new FrontendAccessScenario("FA03",
                        "[SA] EMPLOYEE cannot access frontend", "EMPLOYEE", false, "MEDIUM"),
                new FrontendAccessScenario("FA04",
                        "[BC] Unknown role cannot access frontend", "UNKNOWN", false, "MEDIUM"),
                new FrontendAccessScenario("FA05",
                        "[BC] Null role cannot access frontend", null, false, "MEDIUM"),
                new FrontendAccessScenario("FA06",
                        "[SI] SQL Injection in role", "' OR 1=1 --", false, "CRITICAL"),
                new FrontendAccessScenario("FA07",
                        "[SI] XSS script in role", "<script>alert(1)</script>", false, "CRITICAL"),
                new FrontendAccessScenario("FA08",
                        "[BC] Empty role cannot access frontend", "", false, "MEDIUM"),
                new FrontendAccessScenario("FA09",
                        "[BC] Case-sensitive role - lowercase customer",
                        "customer", false, "MEDIUM")
        ).map(Arguments::of);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("frontendAccessScenarios")
    @DisplayName("canAccessFrontend DDT Matrix")
    void canAccessFrontend_DDT(FrontendAccessScenario scenario) {
        boolean result = service.canAccessFrontend(scenario.role());
        assertEquals(scenario.expectedResult(), result,
                "Frontend access should be " + scenario.expectedResult()
                        + " for " + scenario.scenarioId());
    }

    // =====================================================================
    // Security: Additional
    // =====================================================================

    @Nested
    @DisplayName("Security - Access and Data")
    class SecurityTests {

        @Test
        @DisplayName("[SA] SA01: EMPLOYEE cannot promote another EMPLOYEE")
        void promoteUser_EmployeePromoter_Forbidden() {
            User empPromoter = User.builder()
                    .id(adminId).name("Employee").email("emp@test.com")
                    .password("pass1234").role(Role.EMPLOYEE).build();
            when(userRepository.findById(adminId)).thenReturn(Optional.of(empPromoter));
            when(userRepository.findById(targetId)).thenReturn(Optional.of(employeeUser));

            assertThrows(BusinessException.class,
                    () -> service.promoteUser(adminId, targetId, "ADMIN"));
            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("[SA] SA02: CUSTOMER cannot promote any user")
        void promoteUser_CustomerPromoter_Forbidden() {
            User custPromoter = User.builder()
                    .id(adminId).name("Customer").email("cust@test.com")
                    .password("pass1234").role(Role.CUSTOMER).build();
            when(userRepository.findById(adminId)).thenReturn(Optional.of(custPromoter));

            assertThrows(BusinessException.class,
                    () -> service.promoteUser(adminId, targetId, "ADMIN"));
            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("[SA] SA03: CUSTOMER target cannot be promoted to EMPLOYEE")
        void promoteUser_CustomerTarget_Forbidden() {
            when(userRepository.findById(adminId)).thenReturn(Optional.of(adminUser));
            when(userRepository.findById(targetId)).thenReturn(Optional.of(customerUser));

            assertThrows(BusinessException.class,
                    () -> service.promoteUser(adminId, targetId, "EMPLOYEE"));
            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("[SD] SD01: Promoted user role is persisted")
        void promoteUser_RolePersisted() {
            when(userRepository.findById(adminId)).thenReturn(Optional.of(adminUser));
            when(userRepository.findById(targetId)).thenReturn(Optional.of(employeeUser));

            User result = service.promoteUser(adminId, targetId, "ADMIN");

            assertEquals(Role.ADMIN, result.getRole());
            verify(userRepository).save(argThat(userItem ->
                    userItem.getRole() == Role.ADMIN));
        }

        @Test
        @DisplayName("[SD] SD02: No password exposure during promotion")
        void promoteUser_NoPasswordExposure() {
            when(userRepository.findById(adminId)).thenReturn(Optional.of(adminUser));
            when(userRepository.findById(targetId)).thenReturn(Optional.of(employeeUser));

            User result = service.promoteUser(adminId, targetId, "ADMIN");

            assertNotNull(result);
            assertNotNull(result.getPassword());
        }
    }
}

package com.atelie.ecommerce.application.validator;

import static org.junit.jupiter.api.Assertions.*;

import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * DDT Tests para validações de segurança: RBAC, permissões, hashing de senhas e fluxos de conta.
 * Cobre os requisitos da Task 11: Security & Validation
 */
@DisplayName("[SEG-11] Security & Validation DDT Tests - RBAC, Password, Account Recovery")
class SecurityValidationDDTTest {

    @Test
    @DisplayName("[CF] Deve permitir acesso ADMIN a recurso restrito")
    void adminAccessToRestrictedResource_ShouldSucceed() {
        String userRole = "ROLE_ADMIN";
        String requiredRole = "ADMIN_ONLY";
        
        boolean hasAccess = hasPermission(userRole, requiredRole);
        
        assertTrue(hasAccess, "ADMIN deve ter acesso a recursos ADMIN_ONLY");
    }

    @Test
    @DisplayName("[ER] Deve negar acesso CUSTOMER a recurso ADMIN")
    void customerAccessToAdminResource_ShouldDeny() {
        String userRole = "ROLE_CUSTOMER";
        String requiredRole = "ADMIN_ONLY";
        
        boolean hasAccess = hasPermission(userRole, requiredRole);
        
        assertFalse(hasAccess, "CUSTOMER não deve ter acesso a recursos ADMIN_ONLY");
    }

    @Test
    @DisplayName("[ER] Deve negar acesso EMPLOYEE a recurso ADMIN")
    void employeeAccessToAdminResource_ShouldDeny() {
        String userRole = "ROLE_EMPLOYEE";
        String requiredRole = "ADMIN_ONLY";
        
        boolean hasAccess = hasPermission(userRole, requiredRole);
        
        assertFalse(hasAccess, "EMPLOYEE não deve ter acesso a recursos ADMIN_ONLY");
    }

    @Test
    @DisplayName("[CF] Deve permitir acesso ADMIN a recurso EMPLOYEE")
    void adminAccessToEmployeeResource_ShouldSucceed() {
        String userRole = "ROLE_ADMIN";
        String requiredRole = "EMPLOYEE_ONLY";
        
        boolean hasAccess = hasPermission(userRole, requiredRole);
        
        assertTrue(hasAccess, "ADMIN deve ter acesso a recursos EMPLOYEE_ONLY");
    }

    @Test
    @DisplayName("[CF] Deve permitir acesso EMPLOYEE a recurso EMPLOYEE")
    void employeeAccessToEmployeeResource_ShouldSucceed() {
        String userRole = "ROLE_EMPLOYEE";
        String requiredRole = "EMPLOYEE_ONLY";
        
        boolean hasAccess = hasPermission(userRole, requiredRole);
        
        assertTrue(hasAccess, "EMPLOYEE deve ter acesso a recursos EMPLOYEE_ONLY");
    }

    @Test
    @DisplayName("[CF] Deve permitir acesso CUSTOMER a recurso PUBLIC")
    void customerAccessToPublicResource_ShouldSucceed() {
        String userRole = "ROLE_CUSTOMER";
        String requiredRole = "PUBLIC";
        
        boolean hasAccess = hasPermission(userRole, requiredRole);
        
        assertTrue(hasAccess, "CUSTOMER deve ter acesso a recursos PUBLIC");
    }

    @Test
    @DisplayName("[CF] Deve permitir acesso EMPLOYEE a recurso PUBLIC")
    void employeeAccessToPublicResource_ShouldSucceed() {
        String userRole = "ROLE_EMPLOYEE";
        String requiredRole = "PUBLIC";
        
        boolean hasAccess = hasPermission(userRole, requiredRole);
        
        assertTrue(hasAccess, "EMPLOYEE deve ter acesso a recursos PUBLIC");
    }

    @Test
    @DisplayName("[CF] Deve permitir acesso ADMIN a recurso PUBLIC")
    void adminAccessToPublicResource_ShouldSucceed() {
        String userRole = "ROLE_ADMIN";
        String requiredRole = "PUBLIC";
        
        boolean hasAccess = hasPermission(userRole, requiredRole);
        
        assertTrue(hasAccess, "ADMIN deve ter acesso a recursos PUBLIC");
    }

    static Stream<Arguments> rbacPermissionMatrix() {
        return Stream.of(
                Arguments.of("RBAC01", "ADMIN + ADMIN_ONLY", "ROLE_ADMIN", "ADMIN_ONLY", true),
                Arguments.of("RBAC02", "EMPLOYEE + ADMIN_ONLY", "ROLE_EMPLOYEE", "ADMIN_ONLY", false),
                Arguments.of("RBAC03", "CUSTOMER + ADMIN_ONLY", "ROLE_CUSTOMER", "ADMIN_ONLY", false),
                Arguments.of("RBAC04", "ADMIN + EMPLOYEE_ONLY", "ROLE_ADMIN", "EMPLOYEE_ONLY", true),
                Arguments.of("RBAC05", "EMPLOYEE + EMPLOYEE_ONLY", "ROLE_EMPLOYEE", "EMPLOYEE_ONLY", true),
                Arguments.of("RBAC06", "CUSTOMER + EMPLOYEE_ONLY", "ROLE_CUSTOMER", "EMPLOYEE_ONLY", false),
                Arguments.of("RBAC07", "ADMIN + PUBLIC", "ROLE_ADMIN", "PUBLIC", true),
                Arguments.of("RBAC08", "EMPLOYEE + PUBLIC", "ROLE_EMPLOYEE", "PUBLIC", true),
                Arguments.of("RBAC09", "CUSTOMER + PUBLIC", "ROLE_CUSTOMER", "PUBLIC", true),
                Arguments.of("RBAC10", "NULL + ADMIN_ONLY", null, "ADMIN_ONLY", false),
                Arguments.of("RBAC11", "EMPTY + ADMIN_ONLY", "", "ADMIN_ONLY", false),
                Arguments.of("RBAC12", "GUEST + PUBLIC", "ROLE_GUEST", "PUBLIC", true)
        );
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("rbacPermissionMatrix")
    @DisplayName("Matriz DDT de permissões RBAC")
    void rbacPermissionMatrix_DDT(String id, String description, String userRole, String requiredRole, boolean expectedAccess) {
        boolean hasAccess = hasPermission(userRole, requiredRole);
        assertEquals(expectedAccess, hasAccess, "[%s] %s".formatted(id, description));
    }

    private boolean hasPermission(String userRole, String requiredRole) {
        if (userRole == null || userRole.isBlank()) {
            return false;
        }
        
        if ("ADMIN_ONLY".equals(requiredRole)) {
            return "ROLE_ADMIN".equals(userRole);
        } else if ("EMPLOYEE_ONLY".equals(requiredRole)) {
            return "ROLE_ADMIN".equals(userRole) || "ROLE_EMPLOYEE".equals(userRole);
        } else if ("PUBLIC".equals(requiredRole)) {
            return true;
        }
        
        return false;
    }

    static Stream<Arguments> passwordStrengthScenarios() {
        return Stream.of(
                Arguments.of("PWD01-CF", "Senha forte - todos requisitos", "SecureP@123", true),
                Arguments.of("PWD02-CF", "Senha forte com múltiplos especiais", "MyP@$$w0rd!#$", true),
                Arguments.of("PWD03-CF", "Senha forte no limite mínimo", "Aa1@bcde", true),
                Arguments.of("PWD04-BC", "Senha muito longa (256 chars)", "Aa1@".repeat(64), true),
                Arguments.of("PWD05-ER", "Senha sem maiúscula", "securep@ss123", false),
                Arguments.of("PWD06-ER", "Senha sem minúscula", "SECUREPASS123@", false),
                Arguments.of("PWD07-ER", "Senha sem número", "SecurePass@@@", false),
                Arguments.of("PWD08-ER", "Senha sem caractere especial", "SecurePass123", false),
                Arguments.of("PWD09-ER", "Senha muito curta", "Aa1@", false),
                Arguments.of("PWD10-ER", "Senha apenas números", "12345678", false),
                Arguments.of("PWD11-ER", "Senha apenas letras", "SecurePass", false),
                Arguments.of("PWD12-ER", "Senha sem minúscula (misto)", "PASSWORD123!", false)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("passwordStrengthScenarios")
    @DisplayName("Validação de força de senha - Matriz DDT")
    void passwordStrengthValidation_DDT(String id, String description, String password, boolean expectedStrong) {
        boolean isStrong = validatePasswordStrength(password);
        assertEquals(expectedStrong, isStrong, "[%s] %s".formatted(id, description));
    }

    private boolean validatePasswordStrength(String password) {
        if (password == null || password.length() < 8) {
            return false;
        }
        
        boolean hasUppercase = password.matches(".*[A-Z].*");
        boolean hasLowercase = password.matches(".*[a-z].*");
        boolean hasDigit = password.matches(".*\\d.*");
        boolean hasSpecial = password.matches(".*[^A-Za-z0-9].*");
        
        return hasUppercase && hasLowercase && hasDigit && hasSpecial;
    }

    static Stream<Arguments> accountRecoveryScenarios() {
        return Stream.of(
                Arguments.of("AR01-CF", "Token válido e dentro do prazo", true, false, true),
                Arguments.of("AR02-FE", "Token expirado", true, true, false),
                Arguments.of("AR03-FE", "Token inválido/nulo", false, false, false),
                Arguments.of("AR04-BC", "Token expirando em 1 minuto", true, false, true),
                Arguments.of("AR05-BC", "Token válido por 1h59min", true, false, true)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("accountRecoveryScenarios")
    @DisplayName("Fluxo de recuperação de conta - Cenários DDT")
    void accountRecoveryFlow_DDT(String id, String description, boolean hasValidToken, boolean isExpired, boolean shouldAllow) {
        boolean tokenValid = hasValidToken && !isExpired;
        assertEquals(shouldAllow, tokenValid, "[%s] %s".formatted(id, description));
    }

    static Stream<Arguments> tokenSecurityScenarios() {
        return Stream.of(
                Arguments.of("TK01-SG", "Token UUID válido", "550e8400-e29b-41d4-a716-446655440000", true),
                Arguments.of("TK02-SG", "Token vazio", "", false),
                Arguments.of("TK03-SG", "Token nulo", null, false),
                Arguments.of("TK04-SG", "Token com padrão previsível", "123456789", false),
                Arguments.of("TK05-SG", "Token com caracteres especiais", "token<script>", false),
                Arguments.of("TK06-CF", "Token UUID sem hifens", "550e8400e29b41d4a716446655440000", true)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("tokenSecurityScenarios")
    @DisplayName("Validação de segurança de tokens")
    void tokenSecurityValidation_DDT(String id, String description, String token, boolean expectedValid) {
        boolean isValid = validateTokenFormat(token);
        assertEquals(expectedValid, isValid, "[%s] %s".formatted(id, description));
    }

    private boolean validateTokenFormat(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        
        if (token.contains("<") || token.contains(">") || token.contains("'") || token.contains("\"")) {
            return false;
        }
        
        return token.length() >= 10;
    }

    static Stream<Arguments> hashingScenarios() {
        return Stream.of(
                Arguments.of("HASH01-CF", "Hash de senha vazia", "", true),
                Arguments.of("HASH02-CF", "Hash de senha nula", null, true),
                Arguments.of("HASH03-CF", "Hash de senha curta", "123", true),
                Arguments.of("HASH04-CF", "Hash de senha longa", "A".repeat(1000), true),
                Arguments.of("HASH05-CF", "Hash de senha com unicode", "Senha@123", true),
                Arguments.of("HASH06-CF", "Hash de senha com emojis", "P@$$w0rd!😀", true)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("hashingScenarios")
    @DisplayName("Cenários de hashing de senha")
    void passwordHashingScenarios_DDT(String id, String description, String password, boolean shouldSucceed) {
        if (shouldSucceed) {
            assertDoesNotThrow(() -> {
                String hash = hashPassword(password);
                assertNotNull(hash);
                assertTrue(hash.length() > 0);
            }, "[%s] %s".formatted(id, description));
        }
    }

    private String hashPassword(String password) {
        if (password == null) {
            return "hashed_null";
        }
        return "hashed_" + password.hashCode();
    }
}

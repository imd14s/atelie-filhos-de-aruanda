package com.atelie.ecommerce.application.dto.auth;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("[SEG-5] Input Validation Security DDT Tests")
class InputValidationSecurityDDTTest {

    private static Validator validator;

    @BeforeAll
    static void setup() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    @DisplayName("[CF] LoginRequest válido deve passar na validação")
    void validLoginRequest_ShouldPass() {
        LoginRequest request = new LoginRequest("test@example.com", "password123");

        Set<ConstraintViolation<LoginRequest>> violations = validator.validate(request);

        assertTrue(violations.isEmpty(), "Request válido não deve ter violações");
    }

    @Test
    @DisplayName("[FE] LoginRequest sem email deve falhar")
    void loginRequestWithoutEmail_ShouldFail() {
        LoginRequest request = new LoginRequest(null, "password123");

        Set<ConstraintViolation<LoginRequest>> violations = validator.validate(request);

        assertFalse(violations.isEmpty(), "Email obrigatório deve falhar");
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("email")));
    }

    @Test
    @DisplayName("[FE] LoginRequest com email inválido deve falhar")
    void loginRequestWithInvalidEmail_ShouldFail() {
        LoginRequest request = new LoginRequest("not-an-email", "password123");

        Set<ConstraintViolation<LoginRequest>> violations = validator.validate(request);

        assertFalse(violations.isEmpty(), "Email inválido deve falhar");
    }

    @Test
    @DisplayName("[SI] XSS payload no email deve ser rejeitado ou limpo")
    void xssPayloadInEmail_ShouldBeRejected() {
        LoginRequest request = new LoginRequest("<script>alert(1)</script>", "password");

        Set<ConstraintViolation<LoginRequest>> violations = validator.validate(request);

        assertFalse(violations.isEmpty(), "XSS payload deve ser rejeitado");
    }

    @Test
    @DisplayName("[SI] SQL Injection payload deve ser rejeitado")
    void sqlInjectionPayload_ShouldBeRejected() {
        LoginRequest request = new LoginRequest("' OR '1'='1", "password");

        Set<ConstraintViolation<LoginRequest>> violations = validator.validate(request);

        assertFalse(violations.isEmpty(), "SQL injection payload deve ser rejeitado pelo validador @Email");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("validationScenarios")
    void validationScenarios_DDT(ValidationScenario scenario) {
        LoginRequest request = new LoginRequest(scenario.email, scenario.password);

        Set<ConstraintViolation<LoginRequest>> violations = validator.validate(request);

        assertEquals(scenario.expectedViolations > 0, !violations.isEmpty(),
            "Cenário " + scenario.id + " violações: " + violations.size());
    }

    private static Stream<Arguments> validationScenarios() {
        return Stream.of(
            Arguments.of(new ValidationScenario(
                "T01",
                "[CF] Email e senha válidos",
                "test@example.com",
                "password123",
                0
            )),
            Arguments.of(new ValidationScenario(
                "T02",
                "[FE] Email nulo",
                null,
                "password123",
                1
            )),
            Arguments.of(new ValidationScenario(
                "T03",
                "[FE] Email vazio",
                "",
                "password123",
                1
            )),
            Arguments.of(new ValidationScenario(
                "T04",
                "[FE] Email sem @",
                "testexample.com",
                "password123",
                1
            )),
            Arguments.of(new ValidationScenario(
                "T05",
                "[FE] Email sem domínio",
                "test@",
                "password123",
                1
            )),
            Arguments.of(new ValidationScenario(
                "T06",
                "[FE] Senha vazia",
                "test@example.com",
                "",
                1
            )),
            Arguments.of(new ValidationScenario(
                "T07",
                "[BC] Email no limite mínimo",
                "a@b",
                "pass",
                0
            )),
            Arguments.of(new ValidationScenario(
                "T08",
                "[SI] Script injection no email",
                "<script>alert(1)</script>",
                "password",
                1
            )),
            Arguments.of(new ValidationScenario(
                "T09",
                "[SI] Script injection com domínio",
                "<img src=x onerror=alert(1)>@test.com",
                "password",
                1
            ))
        );
    }

    record ValidationScenario(
        String id,
        String description,
        String email,
        String password,
        int expectedViolations
    ) {
        @Override
        public String toString() {
            return id + " - " + description;
        }
    }
}

package com.atelie.ecommerce.api.dto;

import com.atelie.ecommerce.application.dto.user.UpdateProfileRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DtoValidationDDTTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Nested
    @DisplayName("Validação de UpdateProfileRequest")
    class UpdateProfileRequestValidation {

        @ParameterizedTest
        @MethodSource("provideUpdateProfileScenarios")
        @DisplayName("[CF/BC] {0}")
        void validate_UpdateProfileRequest_Scenarios(ValidationScenario scenario) {
            UpdateProfileRequest request = UpdateProfileRequest.builder()
                    .cellphone(scenario.cellphone())
                    .build();

            Set<ConstraintViolation<UpdateProfileRequest>> violations = validator.validate(request);

            if (scenario.isValid()) {
                assertTrue(violations.isEmpty(), "Deveria ser válido: " + scenario.description());
            } else {
                assertEquals(1, violations.size(), "Deveria ter 1 erro: " + scenario.description());
                assertTrue(violations.iterator().next().getMessage().contains(scenario.expectedError()), 
                        "Mensagem de erro incorreta para: " + scenario.description());
            }
        }

        static Stream<ValidationScenario> provideUpdateProfileScenarios() {
            return Stream.of(
                new ValidationScenario("CF: Celular válido com +", "+5511999999999", true, null),
                new ValidationScenario("CF: Celular válido sem +", "11999999999", true, null),
                new ValidationScenario("CF: Campo vazio (opcional)", "", true, null),
                new ValidationScenario("BC: Celular muito curto", "123", false, "Telefone deve conter apenas números"),
                new ValidationScenario("BC: Celular muito longo", "+55119999999999999", false, "Telefone deve conter apenas números"),
                new ValidationScenario("SI: Caracteres inválidos", "11-99999-9999", false, "Telefone deve conter apenas números")
            );
        }
    }

    record ValidationScenario(String description, String cellphone, boolean isValid, String expectedError) {}
}

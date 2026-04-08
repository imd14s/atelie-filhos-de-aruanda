package com.atelie.ecommerce.application.validator;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class ValidCPFTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    void testValidCPF() {
        TestEntity entity = new TestEntity("12345678909");
        var violations = validator.validate(entity);
        assertTrue(violations.isEmpty(), "CPF válido não deve ter violações");
    }

    @Test
    void testValidCPFWithMask() {
        TestEntity entity = new TestEntity("123.456.789-09");
        var violations = validator.validate(entity);
        assertTrue(violations.isEmpty(), "CPF com máscara deve ser válido");
    }

    @ParameterizedTest
    @ValueSource(strings = {"00000000000", "11111111111", "22222222222", "33333333333", 
                            "44444444444", "55555555555", "66666666666", "77777777777", 
                            "88888888888", "99999999999"})
    void testSequentialCPF(String cpf) {
        TestEntity entity = new TestEntity(cpf);
        var violations = validator.validate(entity);
        assertFalse(violations.isEmpty(), "CPF sequencial deve ser inválido");
    }

    @ParameterizedTest
    @ValueSource(strings = {"12345678901", "98765432109", "00000000190", "11111111112"})
    void testInvalidCPFChecksum(String cpf) {
        TestEntity entity = new TestEntity(cpf);
        var violations = validator.validate(entity);
        assertFalse(violations.isEmpty(), "CPF com dígito verificador inválido deve falhar");
    }

    @Test
    void testInvalidCPFTooShort() {
        TestEntity entity = new TestEntity("123456789");
        var violations = validator.validate(entity);
        assertFalse(violations.isEmpty(), "CPF com menos de 11 dígitos deve falhar");
    }

    @Test
    void testInvalidCPFTooLong() {
        TestEntity entity = new TestEntity("123456789012");
        var violations = validator.validate(entity);
        assertFalse(violations.isEmpty(), "CPF com mais de 11 dígitos deve falhar");
    }

    @Test
    void testNullCPF() {
        TestEntity entity = new TestEntity(null);
        var violations = validator.validate(entity);
        assertTrue(violations.isEmpty(), "CPF nulo deve ser válido (use @NotNull se obrigatório)");
    }

    @Test
    void testBlankCPF() {
        TestEntity entity = new TestEntity("   ");
        var violations = validator.validate(entity);
        assertTrue(violations.isEmpty(), "CPF em branco deve ser válido (use @NotBlank se obrigatório)");
    }

    static class TestEntity {
        @ValidCPF
        private String cpf;

        TestEntity(String cpf) {
            this.cpf = cpf;
        }

        public String getCpf() {
            return cpf;
        }

        public void setCpf(String cpf) {
            this.cpf = cpf;
        }
    }
}
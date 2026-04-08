package com.atelie.ecommerce.application.validator;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class ValidCNPJTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    void testValidCNPJ() {
        TestEntity entity = new TestEntity("11222333000181");
        var violations = validator.validate(entity);
        assertTrue(violations.isEmpty(), "CNPJ válido não deve ter violações");
    }

    @Test
    void testValidCNPJWithMask() {
        TestEntity entity = new TestEntity("11.222.333/0001-81");
        var violations = validator.validate(entity);
        assertTrue(violations.isEmpty(), "CNPJ com máscara deve ser válido");
    }

    @ParameterizedTest
    @ValueSource(strings = {"00000000000000", "11111111111111", "22222222222222"})
    void testSequentialCNPJ(String cnpj) {
        TestEntity entity = new TestEntity(cnpj);
        var violations = validator.validate(entity);
        assertFalse(violations.isEmpty(), "CNPJ sequencial deve ser inválido");
    }

    @Test
    void testInvalidCNPJChecksum() {
        TestEntity entity = new TestEntity("11222333000199");
        var violations = validator.validate(entity);
        assertFalse(violations.isEmpty(), "CNPJ com dígito verificador inválido deve falhar");
    }

    @Test
    void testInvalidCNPJTooShort() {
        TestEntity entity = new TestEntity("112223330001");
        var violations = validator.validate(entity);
        assertFalse(violations.isEmpty(), "CNPJ com menos de 14 dígitos deve falhar");
    }

    @Test
    void testNullCNPJ() {
        TestEntity entity = new TestEntity(null);
        var violations = validator.validate(entity);
        assertTrue(violations.isEmpty(), "CNPJ nulo deve ser válido");
    }

    static class TestEntity {
        @ValidCNPJ
        private String cnpj;

        TestEntity(String cnpj) {
            this.cnpj = cnpj;
        }

        public String getCnpj() {
            return cnpj;
        }

        public void setCnpj(String cnpj) {
            this.cnpj = cnpj;
        }
    }
}
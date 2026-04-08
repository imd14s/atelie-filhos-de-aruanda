package com.atelie.ecommerce.application.validator;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class ValidCEPTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    void testValidCEPWithMask() {
        TestEntity entity = new TestEntity("12345-678");
        var violations = validator.validate(entity);
        assertTrue(violations.isEmpty(), "CEP com máscara deve ser válido");
    }

    @Test
    void testValidCEPWithoutMask() {
        TestEntity entity = new TestEntity("12345678");
        var violations = validator.validate(entity);
        assertTrue(violations.isEmpty(), "CEP sem máscara deve ser válido");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "01001-000",
        "12345-678",
        "20000-000",
        "30000-000",
        "40000-000",
        "50000-000",
        "60000-000",
        "70000-000",
        "80000-000",
        "90000-000",
        "00000000",
        "99999-999"
    })
    void testValidCEPs(String cep) {
        TestEntity entity = new TestEntity(cep);
        var violations = validator.validate(entity);
        assertTrue(violations.isEmpty(), "CEP válido: " + cep);
    }

@ParameterizedTest
	@ValueSource(strings = {
		"1234-5678",
		"1234567",
		"123456789",
		"abcd-efg",
		"12345-6789",
		"00000-0001",
		"99999-9998"
	})
    void testInvalidCEPs(String cep) {
        TestEntity entity = new TestEntity(cep);
        var violations = validator.validate(entity);
        assertFalse(violations.isEmpty(), "CEP inválido deve falhar: " + cep);
    }

    @Test
    void testNullCEP() {
        TestEntity entity = new TestEntity(null);
        var violations = validator.validate(entity);
        assertTrue(violations.isEmpty(), "CEP nulo deve ser válido (use @NotBlank se obrigatório)");
    }

    @Test
    void testCEPWithSpaces() {
        TestEntity entity = new TestEntity("  ");
        var violations = validator.validate(entity);
assertTrue(violations.isEmpty(), "CEP com espacos deve ser valido (use @NotBlank se obrigatorio)");
    }

    static class TestEntity {
        @ValidCEP
        private String cep;

        TestEntity(String cep) {
            this.cep = cep;
        }

        public String getCep() {
            return cep;
        }

        public void setCep(String cep) {
            this.cep = cep;
        }
    }
}
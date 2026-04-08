package com.atelie.ecommerce.application.validator;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class ValidPhoneBRTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    void testValidPhoneWithMask() {
        TestEntity entity = new TestEntity("(11) 99999-9999");
        var violations = validator.validate(entity);
        assertTrue(violations.isEmpty(), "Telefone com máscara deve ser válido");
    }

    @Test
    void testValidPhoneWithoutMask() {
        TestEntity entity = new TestEntity("11999999999");
        var violations = validator.validate(entity);
        assertTrue(violations.isEmpty(), "Telefone sem máscara deve ser válido");
    }

    @Test
    void testValidPhoneWithCountryCode() {
        TestEntity entity = new TestEntity("+5511999999999");
        var violations = validator.validate(entity);
        assertTrue(violations.isEmpty(), "Telefone com código do país deve ser válido");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "(11) 99999-9999",
        "11999999999",
        "+5511999999999",
        "(21) 98888-8888",
        "21988888888",
        "(31) 97777-7777",
        "31977777777"
    })
    void testValidPhones(String phone) {
        TestEntity entity = new TestEntity(phone);
        var violations = validator.validate(entity);
        assertTrue(violations.isEmpty(), "Telefone válido: " + phone);
    }

@ParameterizedTest
	@ValueSource(strings = {
		"123456789",
		"12345",
		"abcd",
		"999999999999999",
		"00 00000-0000",
		"1"
	})
    void testInvalidPhones(String phone) {
        TestEntity entity = new TestEntity(phone);
        var violations = validator.validate(entity);
        assertFalse(violations.isEmpty(), "Telefone inválido deve falhar: " + phone);
    }

    @Test
    void testNullPhone() {
        TestEntity entity = new TestEntity(null);
        var violations = validator.validate(entity);
        assertTrue(violations.isEmpty(), "Telefone nulo deve ser válido (use @NotBlank se obrigatório)");
    }

    @Test
    void testEmptyPhone() {
        TestEntity entity = new TestEntity("");
        var violations = validator.validate(entity);
        assertTrue(violations.isEmpty(), "Telefone vazio deve ser válido (use @NotBlank se obrigatório)");
    }

    @Test
    void testLandlineWithMask() {
        TestEntity entity = new TestEntity("(11) 3333-3333");
        var violations = validator.validate(entity);
        assertTrue(violations.isEmpty(), "Telefone fixo com máscara deve ser válido");
    }

    @Test
    void testLandlineWithoutMask() {
        TestEntity entity = new TestEntity("1133333333");
        var violations = validator.validate(entity);
        assertTrue(violations.isEmpty(), "Telefone fixo sem máscara deve ser válido");
    }

    static class TestEntity {
        @ValidPhoneBR
        private String phone;

        TestEntity(String phone) {
            this.phone = phone;
        }

        public String getPhone() {
            return phone;
        }

        public void setPhone(String phone) {
            this.phone = phone;
        }
    }
}
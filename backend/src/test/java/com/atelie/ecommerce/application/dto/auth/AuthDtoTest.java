package com.atelie.ecommerce.application.dto.auth;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;

import static org.assertj.core.api.Assertions.assertThat;

@JsonTest
class AuthDtoTest {

    @Autowired
    private JacksonTester<LoginRequest> loginTester;

    @Autowired
    private JacksonTester<RegisterRequest> registerTester;

    @Test
    @DisplayName("LoginRequest: Deserialization works")
    void loginRequest_Deserialization() throws Exception {
        String json = """
                {
                    "email": "user@example.com",
                    "password": "secretpassword"
                }
                """;

        var request = loginTester.parse(json).getObject();

        assertThat(request.getEmail()).isEqualTo("user@example.com");
        assertThat(request.getPassword()).isEqualTo("secretpassword");
    }

    @Test
    @DisplayName("RegisterRequest: Deserialization works")
    void registerRequest_Deserialization() throws Exception {
        String json = """
                {
                    "name": "New User",
                    "email": "new@example.com",
                    "password": "password123",
                    "cellphone": "11988887777"
                }
                """;

        var request = registerTester.parse(json).getObject();

        assertThat(request.getName()).isEqualTo("New User");
        assertThat(request.getEmail()).isEqualTo("new@example.com");
        assertThat(request.getPassword()).isEqualTo("password123");
        assertThat(request.getCellphone()).isEqualTo("11988887777");
    }
}

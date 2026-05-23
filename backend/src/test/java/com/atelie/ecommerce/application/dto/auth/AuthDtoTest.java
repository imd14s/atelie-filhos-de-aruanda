package com.atelie.ecommerce.application.dto.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;

@JsonTest
class AuthDtoTest {

	@Autowired
	private JacksonTester<LoginRequest> loginTester;

    @Autowired
    private JacksonTester<RegisterRequest> registerTester;

    @Autowired
    private JacksonTester<GoogleLoginRequest> googleLoginTester;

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

		assertThat(request.getTitle()).isEqualTo("New User");
		assertThat(request.getEmail()).isEqualTo("new@example.com");
		assertThat(request.getPassword()).isEqualTo("password123");
        assertThat(request.getCellphone()).isEqualTo("11988887777");
    }

    @Test
    @DisplayName("GoogleLoginRequest: Deserialization works with v0.2 payload")
    void googleLoginRequest_Deserialization() throws Exception {
        String json = """
                {
                    "accessToken": "ya29.test-access-token",
                    "email": "user@gmail.com",
                    "name": "Google User",
                    "picture": "https://lh3.googleusercontent.com/photo",
                    "googleId": "google-sub-123",
                    "idToken": null
                }
                """;

        var request = googleLoginTester.parse(json).getObject();

        assertThat(request.getAccessToken()).isEqualTo("ya29.test-access-token");
        assertThat(request.getEmail()).isEqualTo("user@gmail.com");
        assertThat(request.getName()).isEqualTo("Google User");
        assertThat(request.getPicture()).isEqualTo("https://lh3.googleusercontent.com/photo");
        assertThat(request.getGoogleId()).isEqualTo("google-sub-123");
        assertThat(request.getIdToken()).isNull();
    }
}

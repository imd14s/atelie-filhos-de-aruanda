package com.atelie.ecommerce.api.auth;

import com.atelie.ecommerce.application.service.auth.AuthService;
import com.atelie.ecommerce.application.dto.auth.VerifyCodeRequest;
import com.atelie.ecommerce.application.dto.auth.VerifyCodeResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AuthControllerValidateCodeTest {

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testValidateCode_ValidCode() {
        // Arrange
        VerifyCodeRequest request = new VerifyCodeRequest("user@example.com", "123456");
        VerifyCodeResponse response = new VerifyCodeResponse(true, "Código verificado com sucesso.", "token123");
        
        when(authService.validateVerificationCode(anyString(), anyString())).thenReturn(response);

        // Act
        ResponseEntity<VerifyCodeResponse> result = authController.validateCode(request);

        // Assert
        assertNotNull(result);
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertTrue(result.getBody().isValid());
        assertEquals("Código verificado com sucesso.", result.getBody().getMessage());
        assertEquals("token123", result.getBody().getToken());
    }

    @Test
    void testValidateCode_InvalidCode() {
        // Arrange
        VerifyCodeRequest request = new VerifyCodeRequest("user@example.com", "wrong");
        VerifyCodeResponse response = new VerifyCodeResponse(false, "Código inválido. Tentativas restantes: 2", null);
        
        when(authService.validateVerificationCode(anyString(), anyString())).thenReturn(response);

        // Act
        ResponseEntity<VerifyCodeResponse> result = authController.validateCode(request);

        // Assert
        assertNotNull(result);
        assertEquals(HttpStatus.BAD_REQUEST, result.getStatusCode());
        assertFalse(result.getBody().isValid());
        assertTrue(result.getBody().getMessage().contains("Código inválido"));
    }

    @Test
    void testValidateCode_ExpiredCode() {
        // Arrange
        VerifyCodeRequest request = new VerifyCodeRequest("user@example.com", "123456");
        VerifyCodeResponse response = new VerifyCodeResponse(false, "Código expirado. Solicite um novo código.", null);
        
        when(authService.validateVerificationCode(anyString(), anyString())).thenReturn(response);

        // Act
        ResponseEntity<VerifyCodeResponse> result = authController.validateCode(request);

        // Assert
        assertNotNull(result);
        assertEquals(HttpStatus.BAD_REQUEST, result.getStatusCode());
        assertFalse(result.getBody().isValid());
        assertEquals("Código expirado. Solicite um novo código.", result.getBody().getMessage());
    }

    @Test
    void testValidateCode_AccountLocked() {
        // Arrange
        VerifyCodeRequest request = new VerifyCodeRequest("user@example.com", "123456");
        VerifyCodeResponse response = new VerifyCodeResponse(false, "Muitas tentativas. Sua conta foi bloqueada por 15 minutos.", null);
        
        when(authService.validateVerificationCode(anyString(), anyString())).thenReturn(response);

        // Act
        ResponseEntity<VerifyCodeResponse> result = authController.validateCode(request);

        // Assert
        assertNotNull(result);
        assertEquals(HttpStatus.BAD_REQUEST, result.getStatusCode());
        assertFalse(result.getBody().isValid());
        assertTrue(result.getBody().getMessage().contains("bloqueada"));
    }
}

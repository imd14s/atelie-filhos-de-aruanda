package com.atelie.ecommerce.api.common.exception;

import com.atelie.ecommerce.application.dto.common.ErrorResponse;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("[SEG-3] ExceptionHandler Security DDT Tests")
class ExceptionHandlerSecurityDDTTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler(new SimpleMeterRegistry());
    }

    @Test
    @DisplayName("[CF] BusinessException deve retornar 422 com JSON padronizado")
    void businessException_ShouldReturn422WithJson() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/test");

        ResponseEntity<ErrorResponse> response = handler.handleBusinessException(
            new BusinessException("Erro de negócio"),
            request
        );

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("about:blank", response.getBody().getType());
        assertEquals(422, response.getBody().getStatus());
    }

    @Test
    @DisplayName("[CF] NotFoundException deve retornar 404 com JSON padronizado")
    void notFoundException_ShouldReturn404WithJson() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/test");

        ResponseEntity<ErrorResponse> response = handler.handleNotFound(
            new NotFoundException("Recurso não encontrado"),
            request
        );

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(404, response.getBody().getStatus());
    }

    @Test
    @DisplayName("[SD] Exceção não deve expor stack trace no response")
    void exception_ShouldNotExposeStackTrace() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/test");

        ResponseEntity<ErrorResponse> response = handler.handleBusinessException(
            new BusinessException("Teste"),
            request
        );

        assertNotNull(response.getBody());
        assertNull(response.getBody().getErrors());
    }

    @Test
    @DisplayName("[SD] Senha não deve aparecer em mensagens de erro")
    void passwordShouldNotAppearInErrorMessage() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/auth/login");

        ResponseEntity<ErrorResponse> response = handler.handleBusinessException(
            new BusinessException("Senha incorreta"),
            request
        );

        assertNotNull(response.getBody());
        String body = response.getBody().toString();
        assertFalse(body.contains("password"), "Senha não deve aparecer no response");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("exceptionScenarios")
    void exceptionScenarios_DDT(ExceptionScenario scenario) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI(scenario.uri);

        ResponseEntity<ErrorResponse> response;
        if (scenario.exception instanceof NotFoundException nf) {
            response = handler.handleNotFound(nf, request);
        } else if (scenario.exception instanceof BusinessException be) {
            response = handler.handleBusinessException(be, request);
        } else {
            throw new IllegalArgumentException("Unknown exception type in scenario");
        }

        assertEquals(scenario.expectedStatus, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(scenario.expectedStatus.value(), response.getBody().getStatus());
    }

    private static Stream<Arguments> exceptionScenarios() {
        return Stream.of(
            Arguments.of(new ExceptionScenario(
                "T01",
                "[CF] BusinessException - 422",
                "/api/test",
                new BusinessException("Erro"),
                HttpStatus.UNPROCESSABLE_ENTITY
            )),
            Arguments.of(new ExceptionScenario(
                "T02",
                "[CF] NotFoundException - 404",
                "/api/test",
                new NotFoundException("Não encontrado"),
                HttpStatus.NOT_FOUND
            )),
            Arguments.of(new ExceptionScenario(
                "T03",
                "[FE] Validation errors com detalhes",
                "/api/products",
                new BusinessException("Validação falhou"),
                HttpStatus.UNPROCESSABLE_ENTITY
            ))
        );
    }

    record ExceptionScenario(
        String id,
        String description,
        String uri,
        Exception exception,
        HttpStatus expectedStatus
    ) {
        @Override
        public String toString() {
            return id + " - " + description;
        }
    }
}

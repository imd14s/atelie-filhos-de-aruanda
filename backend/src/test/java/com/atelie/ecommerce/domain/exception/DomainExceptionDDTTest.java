package com.atelie.ecommerce.domain.exception;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class DomainExceptionDDTTest {

    @ParameterizedTest
    @MethodSource("provideExceptionScenarios")
    @DisplayName("[CF/FE] {0}")
    void exception_Scenarios(ExceptionScenario scenario) {
        RuntimeException exception = scenario.exception();

        assertNotNull(exception);
        assertEquals(scenario.expectedMessage(), exception.getMessage());
        
        if (scenario.cause() != null) {
            assertEquals(scenario.cause(), exception.getCause());
        }
    }

    static Stream<ExceptionScenario> provideExceptionScenarios() {
        Throwable genericCause = new RuntimeException("Original error");

        return Stream.of(
            new ExceptionScenario("T01: BusinessException com mensagem", 
                    new BusinessException("Erro de negócio"), "Erro de negócio", null),
            new ExceptionScenario("T02: BusinessException com causa", 
                    new BusinessException("Erro de negócio", genericCause), "Erro de negócio", genericCause),
            
            new ExceptionScenario("T03: NotFoundException com mensagem", 
                    new NotFoundException("Recurso não encontrado"), "Recurso não encontrado", null),
            
            new ExceptionScenario("T04: MediaStorageException com mensagem", 
                    new MediaStorageException("Falha no bucket"), "Falha no bucket", null),
            new ExceptionScenario("T05: MediaStorageException com causa", 
                    new MediaStorageException("Falha no Cloudinary", genericCause), "Falha no Cloudinary", genericCause),
            
            new ExceptionScenario("T06: UnauthorizedException com mensagem", 
                    new UnauthorizedException("Não autorizado"), "Não autorizado", null),
            
            new ExceptionScenario("T07: ForbiddenException com mensagem", 
                    new ForbiddenException("Acesso negado"), "Acesso negado", null),
            
            new ExceptionScenario("T08: ConflictException com mensagem", 
                    new ConflictException("Conflito de dados"), "Conflito de dados", null)
        );
    }

    record ExceptionScenario(String description, RuntimeException exception, String expectedMessage, Throwable cause) {}
}

package com.atelie.ecommerce.domain.exception;

import static org.junit.jupiter.api.Assertions.*;

import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class DomainExceptionsDDTTest {

    enum ExceptionType {
        NOT_FOUND,
        BUSINESS,
        CONFLICT,
        FORBIDDEN,
        UNAUTHORIZED,
        INVALID_ENTITY,
        DUPLICATE_RESOURCE,
        INSUFFICIENT_STOCK,
        SHIPPING,
        PAYMENT_PROCESSING,
        MEDIA_STORAGE
    }

    record ExceptionScenario(
            String description,
            ExceptionType type,
            String message,
            Throwable cause,
            Class<? extends RuntimeException> expectedClass) {
    }

    @Nested
    @DisplayName("Domain Exception Constructors - DDT")
    class ExceptionConstructorTests {

        @ParameterizedTest(name = "{0}")
        @MethodSource("provideExceptionScenarios")
        void exception_Constructor_Scenarios(ExceptionScenario scenario) {
            RuntimeException exception;

            if (scenario.cause() != null) {
                exception = switch (scenario.type()) {
                    case BUSINESS -> new BusinessException(scenario.message(), scenario.cause());
                    case INVALID_ENTITY -> new InvalidEntityException(scenario.message(), scenario.cause());
                    case SHIPPING -> new ShippingException(scenario.message(), scenario.cause());
                    case PAYMENT_PROCESSING -> new PaymentProcessingException(scenario.message(), scenario.cause());
                    case MEDIA_STORAGE -> new MediaStorageException(scenario.message(), scenario.cause());
                    default -> fail("Exception type does not support cause: " + scenario.type());
                };
            } else {
                exception = switch (scenario.type()) {
                    case NOT_FOUND -> new NotFoundException(scenario.message());
                    case BUSINESS -> new BusinessException(scenario.message());
                    case CONFLICT -> new ConflictException(scenario.message());
                    case FORBIDDEN -> new ForbiddenException(scenario.message());
                    case UNAUTHORIZED -> new UnauthorizedException(scenario.message());
                    case INVALID_ENTITY -> new InvalidEntityException(scenario.message());
                    case DUPLICATE_RESOURCE -> new DuplicateResourceException(scenario.message());
                    case INSUFFICIENT_STOCK -> new InsufficientStockException(scenario.message());
                    case SHIPPING -> new ShippingException(scenario.message());
                    case PAYMENT_PROCESSING -> new PaymentProcessingException(scenario.message());
                    case MEDIA_STORAGE -> new MediaStorageException(scenario.message());
                };
            }

            assertNotNull(exception);
            assertEquals(scenario.message(), exception.getMessage());

            if (scenario.cause() != null) {
                assertEquals(scenario.cause(), exception.getCause());
            }
        }

        static Stream<ExceptionScenario> provideExceptionScenarios() {
            RuntimeException testCause = new RuntimeException("Test cause");
            RuntimeException nestedCause = new RuntimeException("Nested cause");

            return Stream.of(
                new ExceptionScenario("T01: [CF] NotFoundException with message", 
                    ExceptionType.NOT_FOUND, "Resource not found", null, NotFoundException.class),
                new ExceptionScenario("T02: [CF] NotFoundException with empty message", 
                    ExceptionType.NOT_FOUND, "", null, NotFoundException.class),
                new ExceptionScenario("T03: [CF] BusinessException with message", 
                    ExceptionType.BUSINESS, "Business rule violated", null, BusinessException.class),
                new ExceptionScenario("T04: [CF] BusinessException with cause", 
                    ExceptionType.BUSINESS, "Business error", testCause, BusinessException.class),
                new ExceptionScenario("T05: [CF] ConflictException with message", 
                    ExceptionType.CONFLICT, "Resource conflict", null, ConflictException.class),
                new ExceptionScenario("T06: [CF] ForbiddenException with message", 
                    ExceptionType.FORBIDDEN, "Access denied", null, ForbiddenException.class),
                new ExceptionScenario("T07: [CF] UnauthorizedException with message", 
                    ExceptionType.UNAUTHORIZED, "Not authenticated", null, UnauthorizedException.class),
                new ExceptionScenario("T08: [CF] InvalidEntityException with message", 
                    ExceptionType.INVALID_ENTITY, "Invalid entity", null, InvalidEntityException.class),
                new ExceptionScenario("T09: [CF] InvalidEntityException with cause", 
                    ExceptionType.INVALID_ENTITY, "Entity validation failed", testCause, InvalidEntityException.class),
                new ExceptionScenario("T10: [CF] DuplicateResourceException with message", 
                    ExceptionType.DUPLICATE_RESOURCE, "Duplicate resource", null, DuplicateResourceException.class),
                new ExceptionScenario("T11: [CF] InsufficientStockException with message", 
                    ExceptionType.INSUFFICIENT_STOCK, "Insufficient stock", null, InsufficientStockException.class),
                new ExceptionScenario("T12: [CF] ShippingException with message", 
                    ExceptionType.SHIPPING, "Shipping error", null, ShippingException.class),
                new ExceptionScenario("T13: [CF] ShippingException with cause", 
                    ExceptionType.SHIPPING, "Shipping failed", testCause, ShippingException.class),
                new ExceptionScenario("T14: [CF] PaymentProcessingException with message", 
                    ExceptionType.PAYMENT_PROCESSING, "Payment error", null, PaymentProcessingException.class),
                new ExceptionScenario("T15: [CF] PaymentProcessingException with cause", 
                    ExceptionType.PAYMENT_PROCESSING, "Payment failed", nestedCause, PaymentProcessingException.class),
                new ExceptionScenario("T16: [CF] MediaStorageException with message", 
                    ExceptionType.MEDIA_STORAGE, "Media storage error", null, MediaStorageException.class),
                new ExceptionScenario("T17: [CF] MediaStorageException with cause", 
                    ExceptionType.MEDIA_STORAGE, "Storage failed", testCause, MediaStorageException.class),
                new ExceptionScenario("T18: [BC] BusinessException with null message", 
                    ExceptionType.BUSINESS, null, null, BusinessException.class),
                new ExceptionScenario("T19: [BC] InsufficientStockException extends BusinessException", 
                    ExceptionType.INSUFFICIENT_STOCK, "Stock error", null, InsufficientStockException.class)
            );
        }
    }

    @Nested
    @DisplayName("Exception Inheritance Tests")
    class ExceptionInheritanceTests {

        @Test
        void InsufficientStockException_IsBusinessException() {
            InsufficientStockException exception = new InsufficientStockException("Stock error");
            assertTrue(exception instanceof BusinessException);
        }

        @Test
        void AllExceptions_AreRuntimeException() {
            assertTrue(new NotFoundException("test") instanceof RuntimeException);
            assertTrue(new BusinessException("test") instanceof RuntimeException);
            assertTrue(new ConflictException("test") instanceof RuntimeException);
            assertTrue(new ForbiddenException("test") instanceof RuntimeException);
            assertTrue(new UnauthorizedException("test") instanceof RuntimeException);
            assertTrue(new InvalidEntityException("test") instanceof RuntimeException);
            assertTrue(new DuplicateResourceException("test") instanceof RuntimeException);
            assertTrue(new InsufficientStockException("test") instanceof RuntimeException);
            assertTrue(new ShippingException("test") instanceof RuntimeException);
            assertTrue(new PaymentProcessingException("test") instanceof RuntimeException);
            assertTrue(new MediaStorageException("test") instanceof RuntimeException);
        }
    }

    @Nested
    @DisplayName("Exception Equality Tests")
    class ExceptionEqualityTests {

        @Test
        void exceptions_WithSameMessage_AreEqual() {
            NotFoundException ex1 = new NotFoundException("Not found");
            NotFoundException ex2 = new NotFoundException("Not found");
            assertEquals(ex1.getMessage(), ex2.getMessage());
        }

        @Test
        void exceptions_WithSameMessageAndCause_AreEqual() {
            RuntimeException cause = new RuntimeException("Cause");
            BusinessException ex1 = new BusinessException("Error", cause);
            BusinessException ex2 = new BusinessException("Error", cause);
            assertEquals(ex1.getMessage(), ex2.getMessage());
            assertEquals(ex1.getCause(), ex2.getCause());
        }
    }
}
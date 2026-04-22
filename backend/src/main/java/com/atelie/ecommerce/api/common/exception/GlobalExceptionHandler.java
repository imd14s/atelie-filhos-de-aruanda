package com.atelie.ecommerce.api.common.exception;

import java.util.HashMap;
import java.util.Map;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import com.atelie.ecommerce.application.dto.common.ErrorResponse;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.ConflictException;
import com.atelie.ecommerce.domain.exception.DuplicateResourceException;
import com.atelie.ecommerce.domain.exception.ForbiddenException;
import com.atelie.ecommerce.domain.exception.InvalidEntityException;
import com.atelie.ecommerce.domain.exception.MediaStorageException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.exception.UnauthorizedException;

/**
 * Handler global de exceções para a API.
 * 
 * Captura todas as exceções entity retorna respostas padronizadas seguindo RFC 7807.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

        private final Counter error4xxCounter;
        private final Counter error5xxCounter;

        public GlobalExceptionHandler(MeterRegistry meterRegistry) {
                this.error4xxCounter = Counter.builder("api.errors.4xx")
                        .description("Total de erros 4xx")
                        .register(meterRegistry);
                this.error5xxCounter = Counter.builder("api.errors.5xx")
                        .description("Total de erros 5xx")
                        .register(meterRegistry);
        }

        /**
         * Trata erros de validação (@Valid em DTOs).
         * Retorna 400 Bad Request com detalhes dos campos inválidos.
         */
        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ErrorResponse> handleValidationErrors(
                        MethodArgumentNotValidException exception,
                        HttpServletRequest request) {

                Map<String, String> errors = new HashMap<>();
                exception.getBindingResult().getAllErrors().forEach(error -> {
                        String fieldName = error.getObjectName();
                        String errorMessage = error.getDefaultMessage();
                        
                        if (error instanceof FieldError) {
                                fieldName = ((FieldError) error).getField();
                                String rejectedValue = String.valueOf(((FieldError) error).getRejectedValue());
                                log.warn("Erro de validação no campo '{}': {} (Valor rejeitado: {})", 
                                        fieldName, errorMessage, rejectedValue);
                        } else {
                                log.warn("Erro de validação global no objeto '{}': {}", 
                                        fieldName, errorMessage);
                        }
                        
                        errors.put(fieldName, errorMessage);
                });

                ErrorResponse response = new ErrorResponse(
                                "about:blank",
                                "Validação Falhou",
                                HttpStatus.UNPROCESSABLE_ENTITY.value(),
                                "Um ou mais campos possuem valores inválidos",
                                request.getRequestURI(),
                                errors);

                error4xxCounter.increment();
                return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(response);
        }

        /**
         * Trata ConstraintViolationException do Bean Validation (parâmetros de método @RequestParam/@PathVariable).
         * Retorna 400 Bad Request.
         */
        @ExceptionHandler(jakarta.validation.ConstraintViolationException.class)
        public ResponseEntity<ErrorResponse> handleConstraintViolation(
                jakarta.validation.ConstraintViolationException exception,
                HttpServletRequest request) {

            Map<String, String> errors = new HashMap<>();
            exception.getConstraintViolations().forEach(violation -> {
                String propertyPath = violation.getPropertyPath().toString();
                String message = violation.getMessage();
                errors.put(propertyPath, message);
            });

            ErrorResponse response = new ErrorResponse(
                    "about:blank",
                    "Requisição Inválida",
                    HttpStatus.BAD_REQUEST.value(),
                    "Parâmetros da requisição inválidos: " + errors,
                    request.getRequestURI(),
                    errors);

            error4xxCounter.increment();
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        /**
         * Trata erros de desserialização (JSON inválido, tipos incompatíveis).
         * Retorna 400 Bad Request.
         */
        @ExceptionHandler(HttpMessageNotReadableException.class)
        public ResponseEntity<ErrorResponse> handleMessageNotReadable(
                        HttpMessageNotReadableException exception,
                        HttpServletRequest request) {

                log.warn("Erro de desserialização JSON (400 Bad Request): {}", exception.getMessage());

                ErrorResponse response = new ErrorResponse(
                                "about:blank",
                                "Requisição Inválida",
                                HttpStatus.BAD_REQUEST.value(),
                                "O formato da requisição é inválido ou contém tipos de dados incompatíveis.",
                                request.getRequestURI());

                error4xxCounter.increment();
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        /**
         * Trata erros de conversão de parâmetros (ex: String inválida para UUID).
         * Retorna 400 Bad Request em vez de 500.
         */
        @ExceptionHandler(MethodArgumentTypeMismatchException.class)
        public ResponseEntity<ErrorResponse> handleTypeMismatch(
                        MethodArgumentTypeMismatchException exception,
                        HttpServletRequest request) {

                String message = String.format("O parâmetro '%s' possui um formato inválido: '%s'", 
                        exception.getName(), exception.getValue());
                
                log.warn("Erro de conversão de parâmetro (400 Bad Request): {}", message);

                ErrorResponse response = new ErrorResponse(
                                "about:blank",
                                "Parâmetro Inválido",
                                HttpStatus.BAD_REQUEST.value(),
                                message,
                                request.getRequestURI());

                error4xxCounter.increment();
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        /**
         * Trata erros de rota não encontrada (404 real do Spring).
         * Retorna 404 Not Found em vez de 500.
         */
        @ExceptionHandler(NoHandlerFoundException.class)
        public ResponseEntity<ErrorResponse> handleNoHandlerFound(
                        NoHandlerFoundException exception,
                        HttpServletRequest request) {

                ErrorResponse response = new ErrorResponse(
                                "about:blank",
                                "Recurso Não Encontrado",
                                HttpStatus.NOT_FOUND.value(),
                                "A rota solicitada não existe: " + exception.getRequestURL(),
                                request.getRequestURI());

                error4xxCounter.increment();
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }

        /**
         * Trata recursos não encontrados.
         * Retorna 404 Not Found.
         */
        @ExceptionHandler(NotFoundException.class)
        public ResponseEntity<ErrorResponse> handleNotFound(
                        NotFoundException exception,
                        HttpServletRequest request) {

                ErrorResponse response = new ErrorResponse(
                                "about:blank",
                                "Recurso Não Encontrado",
                                HttpStatus.NOT_FOUND.value(),
                                exception.getMessage(),
                                request.getRequestURI());

                error4xxCounter.increment();
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }

        /**
         * Trata recursos duplicados.
         * Retorna 409 Conflict.
         */
        @ExceptionHandler(DuplicateResourceException.class)
        public ResponseEntity<ErrorResponse> handleDuplicateResource(
                        DuplicateResourceException exception,
                        HttpServletRequest request) {

                ErrorResponse response = new ErrorResponse(
                                "about:blank",
                                "Recurso Duplicado",
                                HttpStatus.CONFLICT.value(),
                                exception.getMessage(),
                                request.getRequestURI());

                error4xxCounter.increment();
                return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
        }

        /**
         * Trata conflitos genéricos.
         * Retorna 409 Conflict.
         */
        @ExceptionHandler(ConflictException.class)
        public ResponseEntity<ErrorResponse> handleConflict(
                        ConflictException exception,
                        HttpServletRequest request) {

                ErrorResponse response = new ErrorResponse(
                                "about:blank",
                                "Conflito",
                                HttpStatus.CONFLICT.value(),
                                exception.getMessage(),
                                request.getRequestURI());

                error4xxCounter.increment();
                return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
        }

        /**
         * Trata não autorizado.
         * Retorna 401 Unauthorized.
         */
        @ExceptionHandler(UnauthorizedException.class)
        public ResponseEntity<ErrorResponse> handleUnauthorized(
                        UnauthorizedException exception,
                        HttpServletRequest request) {

                ErrorResponse response = new ErrorResponse(
                                "about:blank",
                                "Não Autorizado",
                                HttpStatus.UNAUTHORIZED.value(),
                                exception.getMessage(),
                                request.getRequestURI());

                error4xxCounter.increment();
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        /**
         * Trata acesso negado (Forbidden).
         * Retorna 403 Forbidden.
         */
        @ExceptionHandler(ForbiddenException.class)
        public ResponseEntity<ErrorResponse> handleForbidden(
                        ForbiddenException exception,
                        HttpServletRequest request) {

                ErrorResponse response = new ErrorResponse(
                                "about:blank",
                                "Acesso Negado",
                                HttpStatus.FORBIDDEN.value(),
                                exception.getMessage(),
                                request.getRequestURI());

                error4xxCounter.increment();
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
        }

        /**
         * Trata AccessDeniedException do Spring Security.
         * Retorna 403 Forbidden.
         */
        @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
        public ResponseEntity<ErrorResponse> handleAccessDenied(
                        org.springframework.security.access.AccessDeniedException exception,
                        HttpServletRequest request) {

                ErrorResponse response = new ErrorResponse(
                                "about:blank",
                                "Acesso Negado",
                                HttpStatus.FORBIDDEN.value(),
                                "Você não tem permissão para acessar este recurso.",
                                request.getRequestURI());

                error4xxCounter.increment();
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
        }

        /**
         * Trata operações não autorizadas de domínio (SecurityException genérica).
         * Retorna 403 Forbidden.
         */
        @ExceptionHandler(SecurityException.class)
        public ResponseEntity<ErrorResponse> handleSecurityException(
                        SecurityException exception,
                        HttpServletRequest request) {

                ErrorResponse response = new ErrorResponse(
                                "about:blank",
                                "Acesso Negado",
                                HttpStatus.FORBIDDEN.value(),
                                exception.getMessage() != null ? exception.getMessage() : "Acesso negado a este recurso.",
                                request.getRequestURI());

                error4xxCounter.increment();
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
        }

        /**
         * Trata credenciais inválidas.
         * Retorna 401 Unauthorized.
         */
        @ExceptionHandler(org.springframework.security.authentication.BadCredentialsException.class)
        public ResponseEntity<ErrorResponse> handleBadCredentials(
                        org.springframework.security.authentication.BadCredentialsException exception,
                        HttpServletRequest request) {

                ErrorResponse response = new ErrorResponse(
                                "about:blank",
                                "Credenciais Inválidas",
                                HttpStatus.UNAUTHORIZED.value(),
                                "Usuário ou senha incorretos",
                                request.getRequestURI());

                error4xxCounter.increment();
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        /**
         * Trata argumentos inválidos (IllegalArgumentException).
         * Retorna 422 Unprocessable Entity para erros de semântica de negócio.
         */
        @ExceptionHandler(IllegalArgumentException.class)
        public ResponseEntity<ErrorResponse> handleIllegalArgument(
                        IllegalArgumentException exception,
                        HttpServletRequest request) {

                log.warn("Argumento ilegal interceptado (422 Unprocessable): {}", exception.getMessage());
                ErrorResponse response = new ErrorResponse(
                                "about:blank",
                                "Argumento Inválido",
                                HttpStatus.UNPROCESSABLE_ENTITY.value(),
                                exception.getMessage(),
                                request.getRequestURI());

                error4xxCounter.increment();
                return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(response);
        }

        /**
         * Trata erros de validação de entidade disparados pelo domínio ou serviço.
         * Retorna 422 Unprocessable Entity.
         */
        @ExceptionHandler(InvalidEntityException.class)
        public ResponseEntity<ErrorResponse> handleInvalidEntity(
                        InvalidEntityException exception,
                        HttpServletRequest request) {

                log.warn("Entidade inválida interceptada (422 Unprocessable): {}", exception.getMessage());
                ErrorResponse response = new ErrorResponse(
                                "about:blank",
                                "Entidade Inválida",
                                HttpStatus.UNPROCESSABLE_ENTITY.value(),
                                exception.getMessage(),
                                request.getRequestURI());

                error4xxCounter.increment();
                return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(response);
        }

        /**
         * Trata erros de regra de negócio.
         * Retorna 422 Unprocessable Entity.
         */
        @ExceptionHandler(BusinessException.class)
        public ResponseEntity<ErrorResponse> handleBusinessException(
                        BusinessException exception,
                        HttpServletRequest request) {

                ErrorResponse response = new ErrorResponse(
                                "about:blank",
                                "Regra de Negócio",
                                HttpStatus.UNPROCESSABLE_ENTITY.value(),
                                exception.getMessage(),
                                request.getRequestURI());

                error4xxCounter.increment();
                return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(response);
        }

        /**
         * Trata erros de armazenamento de mídia (Cloudinary, S3, etc).
         * Retorna 503 Service Unavailable.
         */
        @ExceptionHandler(MediaStorageException.class)
        public ResponseEntity<ErrorResponse> handleMediaStorageException(
                        MediaStorageException exception,
                        HttpServletRequest request) {

                log.error("Erro no armazenamento de mídia: {}", exception.getMessage(), exception);

                ErrorResponse response = new ErrorResponse(
                                "about:blank",
                                "Erro no Upload",
                                HttpStatus.SERVICE_UNAVAILABLE.value(),
                                exception.getMessage(),
                                request.getRequestURI());

                error5xxCounter.increment();
                return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(response);
        }

        /**
         * Trata IllegalStateException como erro de validação de negócio.
         * Retorna 422 Unprocessable Entity.
         */
        @ExceptionHandler(IllegalStateException.class)
        public ResponseEntity<ErrorResponse> handleIllegalStateException(
                        IllegalStateException exception,
                        HttpServletRequest request) {

                ErrorResponse response = new ErrorResponse(
                                "about:blank",
                                "Erro de Processamento",
                                HttpStatus.UNPROCESSABLE_ENTITY.value(),
                                exception.getMessage(),
                                request.getRequestURI());

                error4xxCounter.increment();
                return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(response);
        }

        /**
         * Trata violações de integridade de dados (ex: persistência de SKU duplicado).
         * Retorna 409 Conflict.
         */
        @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
        public ResponseEntity<ErrorResponse> handleDataIntegrity(
                        org.springframework.dao.DataIntegrityViolationException exception,
                        HttpServletRequest request) {
                
                String fullMessage = exception.getMostSpecificCause().getMessage();
                log.warn("Violação de integridade de dados (409 Conflict): {}", fullMessage);
                
                String message = "Erro de integridade de dados. Verifique os campos obrigatórios entity duplicados.";
                String lowerMsg = fullMessage != null ? fullMessage.toLowerCase() : "";
                
                boolean isDuplicate = lowerMsg.contains("duplicate") || lowerMsg.contains("unique constraint") || lowerMsg.contains("já existe");
                boolean isNull = lowerMsg.contains("null value") || lowerMsg.contains("violates not-null constraint") || lowerMsg.contains("não pode ser nulo");

                if (lowerMsg.contains("sku") || lowerMsg.contains("product_variants_sku") || lowerMsg.contains("ux_product_variants_sku")) {
                    message = isDuplicate ? "Já existe um produto ou variante com este SKU." : "O SKU é obrigatório entity não pôde ser gerado automaticamente.";
                } else if (lowerMsg.contains("idx_product_media_cover") || lowerMsg.contains("idx_product_global_media_cover")) {
                    message = "Cada variante do produto deve ter exatamente uma imagem de capa.";
                } else if (lowerMsg.contains("idx_product_variant_main")) {
                    message = "O produto deve ter exatamente uma variante marcada como principal.";
                } else if (isDuplicate) {
                    // Tentar extrair o valor/campo da mensagem se possível (PostgreSQL style)
                    if (fullMessage != null && lowerMsg.contains("key (")) {
                        int start = lowerMsg.indexOf("key (") + 5;
                        int end = lowerMsg.indexOf(")", start);
                        if (start > 4 && end > start) {
                            message = "Conflito: Já existe um registro com o valor '" + fullMessage.substring(start, end) + "' duplicado.";
                        } else {
                            message = "Conflito: Já existe um registro com estes dados únicos no sistema.";
                        }
                    } else {
                        message = "Conflito: Já existe um registro com estes dados únicos no sistema.";
                    }
                } else if (isNull) {
                    // Tentar extrair a coluna da mensagem (ex: "column "sku" of relation "product_variants"")
                    String columnInfo = "";
                    if (fullMessage != null && lowerMsg.contains("column \"")) {
                        int start = lowerMsg.indexOf("column \"") + 8;
                        int end = lowerMsg.indexOf("\"", start);
                        if (start > 7 && end > start) {
                            columnInfo = " (Campo: " + fullMessage.substring(start, end) + ")";
                        }
                    }
                    message = "Erro: Um campo obrigatório não foi preenchido corretamente." + columnInfo;
                }

                ErrorResponse response = new ErrorResponse(
                                "about:blank",
                                "Conflito de Dados",
                                HttpStatus.CONFLICT.value(),
                                message,
                                request.getRequestURI());

                error4xxCounter.increment();
                return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
        }

        /**
         * Trata exceções de persistência do JPA (ex: problemas no flush, entidades detached).
         */
        @ExceptionHandler(jakarta.persistence.PersistenceException.class)
        public ResponseEntity<ErrorResponse> handleJpaPersistence(
                        jakarta.persistence.PersistenceException exception,
                        HttpServletRequest request) {
                
                log.error("Erro JPA (PersistenceException): {}", exception.getMessage());
                
                String message = "Erro ao sincronizar dados com o banco. Pressione F5 entity tente novamente.";
                if (exception.getMessage() != null && exception.getMessage().contains("detached entity")) {
                    message = "Conflito de estado: A imagem ou variante já existe entity não pôde ser atualizada de forma atômica.";
                }

                ErrorResponse response = new ErrorResponse(
                                "about:blank",
                                "Erro de Sincronização JPA",
                                HttpStatus.CONFLICT.value(),
                                message,
                                request.getRequestURI());

                error5xxCounter.increment();
                return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
        }

        /**
         * Trata erros de uso incorreto da API de persistência (ex: detached entity passed to persist).
         * Retorna 500 ou 400 dependendo da causa, mas com log entity mensagem tratada.
         */
        @ExceptionHandler(org.springframework.dao.InvalidDataAccessApiUsageException.class)
        public ResponseEntity<ErrorResponse> handleInvalidDataAccessUsage(
                        org.springframework.dao.InvalidDataAccessApiUsageException exception,
                        HttpServletRequest request) {
                
                log.error("Erro de persistência (InvalidDataAccessApiUsageException): {}", exception.getMessage());
                
                String message = "Erro ao processar persistência de dados. Verifique se há conflito de IDs ou referências circulares.";
                if (exception.getMessage() != null && exception.getMessage().contains("detached entity passed to persist")) {
                    message = "Falha de consistência: O sistema tentou salvar uma referência (mídia ou variante) que já existe ou está em estado inconsistente.";
                }

                ErrorResponse response = new ErrorResponse(
                                "about:blank",
                                "Erro de Persistência",
                                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                                message,
                                request.getRequestURI());

                error5xxCounter.increment();
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }

        /**
         * Trata erros de autenticação (401).
         * Retorna resposta padronizada para requisições não autenticadas.
         */
        @ExceptionHandler(org.springframework.security.core.AuthenticationException.class)
        public ResponseEntity<ErrorResponse> handleAuthenticationException(
                        org.springframework.security.core.AuthenticationException exception,
                        HttpServletRequest request) {

                ErrorResponse response = new ErrorResponse(
                                "about:blank",
                                "Não Autenticado",
                                HttpStatus.UNAUTHORIZED.value(),
                                "Autenticação necessária para acessar este recurso",
                                request.getRequestURI());

                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        /**
         * Trata exceções genéricas não capturadas.
         * Retorna 500 Internal Server Error.
         */
        @ExceptionHandler(Exception.class)
        public ResponseEntity<ErrorResponse> handleGenericException(
                        Exception exception,
                        HttpServletRequest request) {

                // Log detalhado para o desenvolvedor (no console/logs)
                log.error("Erro inesperado [{}]: {}", exception.getClass().getSimpleName(), exception.getMessage(), exception);

                ErrorResponse response = new ErrorResponse(
                                "about:blank",
                                "Erro Interno do Servidor",
                                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                                "Ocorreu um erro inesperado. Por favor, tente novamente mais tarde.",
                                request.getRequestURI());

                error5xxCounter.increment();
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
}

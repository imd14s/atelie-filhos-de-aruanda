package com.atelie.ecommerce.api.common.exception;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;

import com.atelie.ecommerce.application.dto.common.ErrorResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.audit.ErrorLogService;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.ConflictException;
import com.atelie.ecommerce.domain.exception.DuplicateResourceException;
import com.atelie.ecommerce.domain.exception.ForbiddenException;
import com.atelie.ecommerce.domain.exception.InsufficientStockException;
import com.atelie.ecommerce.domain.exception.InvalidEntityException;
import com.atelie.ecommerce.domain.exception.InvalidPricingException;
import com.atelie.ecommerce.domain.exception.MediaStorageException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.exception.UnauthorizedException;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

/**
 * Handler global de exceções para a API.
 *
 * <p>
 * Captura todas as exceções e retorna respostas padronizadas seguindo RFC
 * 7807.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	private final Counter error4xxCounter;
	private final Counter error5xxCounter;
	private ErrorLogService errorLogService;

	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.StaffNotificationService staffNotificationService;
	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.AlertDeduplicationService alertDeduplicationService;

	public GlobalExceptionHandler(MeterRegistry meterRegistry) {
		this.error4xxCounter = Counter.builder("api.errors.4xx").description("Total de erros 4xx")
				.register(meterRegistry);
		this.error5xxCounter = Counter.builder("api.errors.5xx").description("Total de erros 5xx")
				.register(meterRegistry);
	}

	@Autowired(required = false)
	public void setErrorLogService(ErrorLogService errorLogService) {
		this.errorLogService = errorLogService;
	}

	private ResponseEntity<ErrorResponse> buildErrorResponse(HttpStatus status, String code, String message,
			HttpServletRequest request) {
		ErrorResponse response = new ErrorResponse("about:blank", code, status.value(), message,
				request.getRequestURI());
		if (status.is4xxClientError()) {
			error4xxCounter.increment();
		} else {
			error5xxCounter.increment();
		}
		return ResponseEntity.status(status).body(response);
	}

@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorResponse> handleValidationErrors(MethodArgumentNotValidException exception,
			HttpServletRequest request) {

		Map<String, String> errors = new HashMap<>();
		final List<Boolean> securityFlags = new ArrayList<>();

		exception.getBindingResult().getAllErrors().forEach(error -> {
			String fieldName = error.getObjectName();
			String errorMessage = error.getDefaultMessage();

			if (error instanceof FieldError fieldError) {
				fieldName = fieldError.getField();
				String rejectedValue = String.valueOf(fieldError.getRejectedValue());
				log.warn("Validation error on field '{}': {} (Rejected value: {})", fieldName, errorMessage,
						rejectedValue);
			} else {
				log.warn("Global validation error on object '{}': {}", fieldName, errorMessage);
			}

			boolean isSecurityError = errorMessage != null && (errorMessage.toLowerCase().contains("xss") 
					|| errorMessage.toLowerCase().contains("sql")
					|| errorMessage.toLowerCase().contains("malicious")
					|| errorMessage.toLowerCase().contains("path traversal")
					|| errorMessage.toLowerCase().contains("html não permitido"));
			if (isSecurityError) {
				securityFlags.add(true);
			}

			errors.put(fieldName, errorMessage);
		});

		boolean isSecurityValidation = !securityFlags.isEmpty();
		HttpStatus status = HttpStatus.UNPROCESSABLE_ENTITY;
		String code = isSecurityValidation ? "Security Validation Failed" : "Validation Failed";

		ErrorResponse response = new ErrorResponse("about:blank", code, status.value(),
				isSecurityValidation ? "Security validation failed. Input contains prohibited patterns." 
						: "One or more fields have invalid values", request.getRequestURI(), errors);

		error4xxCounter.increment();
		return ResponseEntity.status(status).body(response);
	}

	@ExceptionHandler(jakarta.validation.ConstraintViolationException.class)
	public ResponseEntity<ErrorResponse> handleConstraintViolation(
			jakarta.validation.ConstraintViolationException exception, HttpServletRequest request) {

		Map<String, String> errors = new HashMap<>();
		exception.getConstraintViolations().forEach(violation -> {
			String propertyPath = violation.getPropertyPath().toString();
			String message = violation.getMessage();
			errors.put(propertyPath, message);
		});

		ErrorResponse response = new ErrorResponse("about:blank", "Validation Failed", HttpStatus.UNPROCESSABLE_ENTITY.value(),
				"Invalid request parameters: " + errors, request.getRequestURI(), errors);

		error4xxCounter.increment();
		return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(response);
	}

	/**
	 * Trata erros de desserialização (JSON inválido, tipos incompatíveis). Retorna
	 * 400 Bad Request.
	 */
	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ErrorResponse> handleMessageNotReadable(HttpMessageNotReadableException exception,
			HttpServletRequest request) {

		log.warn("Erro de desserialização JSON (400 Bad Request): {}", exception.getMessage());

		ErrorResponse response = new ErrorResponse("about:blank", "Requisição Inválida", HttpStatus.BAD_REQUEST.value(),
				"O formato dos dados enviados na requisição é inválido ou não pode ser processado pelo servidor. Verifique o tipo de conteúdo (Content-Type) e a estrutura dos dados.",
				request.getRequestURI());

		error4xxCounter.increment();
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}

	/**
	 * Trata erros de conversão de parâmetros (ex: String inválida para UUID).
	 * Retorna 400 Bad Request em vez de 500.
	 */
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException exception,
			HttpServletRequest request) {

		String message = String.format("O parâmetro '%s' possui um formato inválido: '%s'", exception.getName(),
				exception.getValue());

		log.warn("Erro de conversão de parâmetro (400 Bad Request): {}", message);

		ErrorResponse response = new ErrorResponse("about:blank", "Parâmetro Inválido", HttpStatus.BAD_REQUEST.value(),
				message, request.getRequestURI());

		error4xxCounter.increment();
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}

	/**
	 * Trata erros de rota não encontrada (404 real do Spring). Retorna 404 Not
	 * Found em vez de 500.
	 */
	@ExceptionHandler(NoHandlerFoundException.class)
	public ResponseEntity<ErrorResponse> handleNoHandlerFound(NoHandlerFoundException exception,
			HttpServletRequest request) {

		ErrorResponse response = new ErrorResponse("about:blank", "Recurso Não Encontrado", HttpStatus.NOT_FOUND.value(),
				"A rota solicitada não existe: " + exception.getRequestURL(), request.getRequestURI());

		error4xxCounter.increment();
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ErrorResponse> handleMethodNotAllowed(HttpRequestMethodNotSupportedException exception,
			HttpServletRequest request) {
		log.warn("Método não suportado (405): {} {}", request.getMethod(), request.getRequestURI());

		sendMethodNotAllowedScanAlert(request.getRemoteAddr(), request.getRequestURI(), request.getMethod());

		ErrorResponse response = new ErrorResponse("about:blank", "Método Não Permitido", HttpStatus.METHOD_NOT_ALLOWED.value(),
				"O método HTTP utilizado não é suportado para esta rota.", request.getRequestURI());

		error4xxCounter.increment();
		return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(response);
	}

	/** Trata recursos não encontrados. Retorna 404 Not Found. */
	@ExceptionHandler(NotFoundException.class)
	public ResponseEntity<ErrorResponse> handleNotFound(NotFoundException exception, HttpServletRequest request) {

		ErrorResponse response = new ErrorResponse("about:blank", "Recurso Não Encontrado", HttpStatus.NOT_FOUND.value(),
				exception.getMessage(), request.getRequestURI());

		error4xxCounter.increment();
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
	}

	/** Trata recursos duplicados. Retorna 409 Conflict. */
	@ExceptionHandler(DuplicateResourceException.class)
	public ResponseEntity<ErrorResponse> handleDuplicateResource(DuplicateResourceException exception,
			HttpServletRequest request) {

		ErrorResponse response = new ErrorResponse("about:blank", "Recurso Duplicado", HttpStatus.CONFLICT.value(),
				exception.getMessage(), request.getRequestURI());

		error4xxCounter.increment();
		return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
	}

	/** Trata conflitos genéricos. Retorna 409 Conflict. */
	@ExceptionHandler(ConflictException.class)
	public ResponseEntity<ErrorResponse> handleConflict(ConflictException exception, HttpServletRequest request) {

		ErrorResponse response = new ErrorResponse("about:blank", "Conflito", HttpStatus.CONFLICT.value(),
				exception.getMessage(), request.getRequestURI());

		error4xxCounter.increment();
		return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
	}

	/** Trata não autorizado. Retorna 401 Unauthorized. */
	@ExceptionHandler(UnauthorizedException.class)
	public ResponseEntity<ErrorResponse> handleUnauthorized(UnauthorizedException exception,
			HttpServletRequest request) {

		ErrorResponse response = new ErrorResponse("about:blank", "Não Autorizado", HttpStatus.UNAUTHORIZED.value(),
				exception.getMessage(), request.getRequestURI());

		error4xxCounter.increment();
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
	}

	/** Trata acesso negado (Forbidden). Retorna 403 Forbidden. */
	@ExceptionHandler(ForbiddenException.class)
	public ResponseEntity<ErrorResponse> handleForbidden(ForbiddenException exception, HttpServletRequest request) {

		ErrorResponse response = new ErrorResponse("about:blank", "Acesso Negado", HttpStatus.FORBIDDEN.value(),
				exception.getMessage(), request.getRequestURI());

		error4xxCounter.increment();
		return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
	}

	/** Trata AccessDeniedException do Spring Security. Retorna 403 Forbidden. */
	@ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
	public ResponseEntity<ErrorResponse> handleAccessDenied(
			org.springframework.security.access.AccessDeniedException exception, HttpServletRequest request) {

		ErrorResponse response = new ErrorResponse("about:blank", "Acesso Negado", HttpStatus.FORBIDDEN.value(),
				"Você não tem permissão para acessar este recurso.", request.getRequestURI());

		error4xxCounter.increment();
		return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
	}

	/**
	 * Trata operações não autorizadas de domínio (SecurityException genérica).
	 * Retorna 403 Forbidden.
	 */
	@ExceptionHandler(SecurityException.class)
	public ResponseEntity<ErrorResponse> handleSecurityException(SecurityException exception,
			HttpServletRequest request) {

		ErrorResponse response = new ErrorResponse("about:blank", "Acesso Negado", HttpStatus.FORBIDDEN.value(),
				exception.getMessage() != null ? exception.getMessage() : "Acesso negado a este recurso.",
				request.getRequestURI());

		error4xxCounter.increment();
		return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
	}

	/** Trata credenciais inválidas. Retorna 401 Unauthorized. */
	@ExceptionHandler(org.springframework.security.authentication.BadCredentialsException.class)
	public ResponseEntity<ErrorResponse> handleBadCredentials(
			org.springframework.security.authentication.BadCredentialsException exception, HttpServletRequest request) {

		ErrorResponse response = new ErrorResponse("about:blank", "Credenciais Inválidas",
				HttpStatus.UNAUTHORIZED.value(), "Usuário ou senha incorretos", request.getRequestURI());

		error4xxCounter.increment();
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
	}

	/**
	 * Trata erros de validação da precificação. Retorna 400 Bad Request,
	 * conforme o contrato do módulo financeiro.
	 */
	@ExceptionHandler(InvalidPricingException.class)
	public ResponseEntity<ErrorResponse> handleInvalidPricing(InvalidPricingException exception,
			HttpServletRequest request) {

		log.warn("Precificação inválida interceptada (400 Bad Request): {}", exception.getMessage());
		ErrorResponse response = new ErrorResponse("about:blank", "Precificação Inválida",
				HttpStatus.BAD_REQUEST.value(), exception.getMessage(), request.getRequestURI());

		error4xxCounter.increment();
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}

	/**
	 * Trata argumentos inválidos (IllegalArgumentException). Retorna 422
	 * Unprocessable Entity para erros de semântica de negócio.
	 */
	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException exception,
			HttpServletRequest request) {

		log.warn("Argumento ilegal interceptado (422 Unprocessable): {}", exception.getMessage());
		ErrorResponse response = new ErrorResponse("about:blank", "Argumento Inválido",
				HttpStatus.UNPROCESSABLE_ENTITY.value(), exception.getMessage(), request.getRequestURI());

		error4xxCounter.increment();
		return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(response);
	}

	/**
	 * Trata erros de validação de entidade disparados pelo domínio ou serviço.
	 * Retorna 422 Unprocessable Entity.
	 */
	@ExceptionHandler(InvalidEntityException.class)
	public ResponseEntity<ErrorResponse> handleInvalidEntity(InvalidEntityException exception,
			HttpServletRequest request) {

		log.warn("Entidade inválida interceptada (422 Unprocessable): {}", exception.getMessage());
		ErrorResponse response = new ErrorResponse("about:blank", "Entidade Inválida",
				HttpStatus.UNPROCESSABLE_ENTITY.value(), exception.getMessage(), request.getRequestURI());

		error4xxCounter.increment();
		return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(response);
	}

	/** Trata erros de regra de negócio. Retorna 422 Unprocessable Entity. */
	@ExceptionHandler(BusinessException.class)
	public ResponseEntity<ErrorResponse> handleBusinessException(BusinessException exception,
			HttpServletRequest request) {

		ErrorResponse response = new ErrorResponse("about:blank", "Regra de Negócio",
				HttpStatus.UNPROCESSABLE_ENTITY.value(), exception.getMessage(), request.getRequestURI());

		error4xxCounter.increment();
		return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(response);
	}

	/** Trata falta de estoque. Retorna 422 Unprocessable Entity. */
    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<ErrorResponse> handleInsufficientStock(InsufficientStockException exception,
            HttpServletRequest request) {

        ErrorResponse response = new ErrorResponse("about:blank", "Estoque Insuficiente",
                HttpStatus.UNPROCESSABLE_ENTITY.value(), exception.getMessage(), request.getRequestURI());

        error4xxCounter.increment();
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(response);
    }

    /** Trata requisições que não são multipart/form-data quando o endpoint
     *  exige upload de arquivo. Retorna 400 Bad Request em vez de 500,
     *  evitando que MultipartException caia no handler genérico (500). */
    @ExceptionHandler(org.springframework.web.multipart.MultipartException.class)
    public ResponseEntity<ErrorResponse> handleMultipartException(
            org.springframework.web.multipart.MultipartException exception,
            HttpServletRequest request) {
        log.warn("Requisição não é multipart: {}", exception.getMessage());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "REQUISICAO_INVALIDA",
                "A requisição deve ser multipart/form-data para upload de arquivos.", request);
    }

    /**
     * Trata erros de armazenamento de mídia (Cloudinary, S3, etc). Retorna 503
     * Service Unavailable.
     */
    @ExceptionHandler(MediaStorageException.class)
    public ResponseEntity<ErrorResponse> handleMediaStorageException(MediaStorageException exception,
            HttpServletRequest request) {

        log.error("Erro no armazenamento de mídia: {}", exception.getMessage(), exception);

        sendDatabaseOrStorageUnavailableAlert("STORAGE", exception.getMessage());

        ErrorResponse response = new ErrorResponse("about:blank", "Erro no Upload",
                HttpStatus.SERVICE_UNAVAILABLE.value(), exception.getMessage(), request.getRequestURI());

        error5xxCounter.increment();
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(response);
    }

	/**
	 * Trata IllegalStateException como erro de validação de negócio. Retorna 422
	 * Unprocessable Entity.
	 */
	@ExceptionHandler(IllegalStateException.class)
	public ResponseEntity<ErrorResponse> handleIllegalStateException(IllegalStateException exception,
			HttpServletRequest request) {

		ErrorResponse response = new ErrorResponse("about:blank", "Erro de Processamento",
				HttpStatus.UNPROCESSABLE_ENTITY.value(), exception.getMessage(), request.getRequestURI());

		error4xxCounter.increment();
		return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(response);
	}

	/**
	 * Trata violações de integridade de dados (ex: persistência de SKU duplicado).
	 * Retorna 409 Conflict.
	 */
	@ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
	public ResponseEntity<ErrorResponse> handleDataIntegrity(
			org.springframework.dao.DataIntegrityViolationException exception, HttpServletRequest request) {

		String fullMessage = exception.getMostSpecificCause().getMessage();
		// SQLState é a fonte mais confiável para distinguir o tipo de violação:
		// 23505 = unique violation (duplicado), 23502 = not-null violation,
		// 23503 = FK violation, 23514 = check violation. O fallback de string
		// fica como rede de segurança quando o SQLState não estiver acessível.
		String sqlState = extractSqlState(exception);
		log.warn("Violação de integridade de dados (409 Conflict) [SQLState={}]: {}", sqlState, fullMessage);

		String message = "Ocorreu um erro de integridade de dados no banco de dados. Verifique se as informações enviadas são válidas e não duplicam registros existentes.";
		String lowerMsg = fullMessage != null ? fullMessage.toLowerCase() : "";

		boolean isDuplicate = "23505".equals(sqlState) || lowerMsg.contains("duplicate")
				|| lowerMsg.contains("unique constraint") || lowerMsg.contains("já existe");
		boolean isNull = "23502".equals(sqlState) || lowerMsg.contains("null value")
				|| lowerMsg.contains("violates not-null constraint") || lowerMsg.contains("não pode ser nulo");

		if (lowerMsg.contains("sku") || lowerMsg.contains("product_variants_sku")
				|| lowerMsg.contains("ux_product_variants_sku")) {
			message = isDuplicate ? "Já existe um produto ou variante com este SKU."
					: "O SKU é obrigatório e não pôde ser gerado automaticamente.";
		} else if (lowerMsg.contains("idx_product_media_cover") || lowerMsg.contains("idx_product_global_media_cover")) {
			message = "Cada variante do produto deve ter exatamente uma imagem de capa.";
		} else if (lowerMsg.contains("idx_product_variant_main")) {
			message = "O produto deve ter exatamente uma variante marcada como principal.";
		} else if (isDuplicate) {
			// Tentar extrair o valor/campo da mensagem se possível (PostgreSQL style)
			if (fullMessage != null && lowerMsg.contains("key (")) {
				int start = lowerMsg.indexOf("key (") + 5;
				int endIndex = lowerMsg.indexOf(")", start);
				if (start > 4 && endIndex > start) {
					message = "Conflito: Já existe um registro com o valor '" + fullMessage.substring(start, endIndex)
							+ "' duplicado.";
				} else {
					message = "Conflito: Já existe um registro com estes dados únicos no sistema.";
				}
			} else {
				message = "Conflito: Já existe um registro com estes dados únicos no sistema.";
			}
		} else if (isNull) {
			// Tentar extrair a coluna da mensagem (ex: "column "sku" of relation
			// "product_variants"")
			String columnInfo = "";
			if (fullMessage != null && lowerMsg.contains("column \"")) {
				int start = lowerMsg.indexOf("column \"") + 8;
				int endIndex = lowerMsg.indexOf("\"", start);
				if (start > 7 && endIndex > start) {
					columnInfo = " (Campo: " + fullMessage.substring(start, endIndex) + ")";
				}
			}
			message = "Erro: Um campo obrigatório não foi preenchido corretamente." + columnInfo;
		}

		ErrorResponse response = new ErrorResponse("about:blank", "Conflito de Dados", HttpStatus.CONFLICT.value(),
				message, request.getRequestURI());

		error4xxCounter.increment();
		return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
	}

	/**
	 * Trata exceções de persistência do JPA (ex: problemas no flush, entidades
	 * detached).
	 */
	@ExceptionHandler(jakarta.persistence.PersistenceException.class)
	public ResponseEntity<ErrorResponse> handleJpaPersistence(jakarta.persistence.PersistenceException exception,
			HttpServletRequest request) {

		log.error("Erro JPA (PersistenceException): {}", exception.getMessage());

		if (errorLogService != null) {
			errorLogService.logSystemError(exception, request, resolvePrincipal());
		}
		sendDatabaseOrStorageUnavailableAlert("DATABASE", exception.getMessage());

		String message = "Ocorreu um erro ao processar a requisição devido a dados inválidos ou malformados. Revise o corpo da requisição e tente novamente.";
		if (exception.getMessage() != null && exception.getMessage().contains("detached entity")) {
			message = "Conflito de estado: A imagem ou variante já existe e não pôde ser atualizada de forma atômica.";
		}

		ErrorResponse response = new ErrorResponse("about:blank", "Erro de Sincronização JPA",
				HttpStatus.CONFLICT.value(), message, request.getRequestURI());

		error5xxCounter.increment();
		return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
	}

	/**
	 * Trata erros de uso incorreto da API de persistência (ex: detached entity
	 * passed to persist). Retorna 500 ou 400 dependendo da causa, mas com log
	 * e mensagem tratada.
	 */
	@ExceptionHandler(org.springframework.dao.InvalidDataAccessApiUsageException.class)
	public ResponseEntity<ErrorResponse> handleInvalidDataAccessUsage(
			org.springframework.dao.InvalidDataAccessApiUsageException exception, HttpServletRequest request) {

		log.error("Erro de persistência (InvalidDataAccessApiUsageException): {}", exception.getMessage());

		if (errorLogService != null) {
			errorLogService.logSystemError(exception, request, resolvePrincipal());
		}
		sendDatabaseOrStorageUnavailableAlert("DATABASE", exception.getMessage());

		String message = "O servidor não conseguiu ler ou interpretar os dados enviados. Certifique-se de que o formato (JSON/XML) está correto e sem caracteres inválidos.";
		if (exception.getMessage() != null && exception.getMessage().contains("detached entity passed to persist")) {
			message = "Falha de consistência: O sistema tentou salvar uma referência (mídia ou variante) que já existe ou está em estado inconsistente.";
		}

		ErrorResponse response = new ErrorResponse("about:blank", "Erro de Persistência",
				HttpStatus.INTERNAL_SERVER_ERROR.value(), message, request.getRequestURI());

		error5xxCounter.increment();
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
	}

	/**
	 * Trata erros de autenticação (401). Retorna resposta padronizada para
	 * requisições não autenticadas.
	 */
	@ExceptionHandler(org.springframework.security.core.AuthenticationException.class)
	public ResponseEntity<ErrorResponse> handleAuthenticationException(
			org.springframework.security.core.AuthenticationException exception, HttpServletRequest request) {

		ErrorResponse response = new ErrorResponse("about:blank", "Não Autenticado", HttpStatus.UNAUTHORIZED.value(),
				"Autenticação necessária para acessar este recurso", request.getRequestURI());

		return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
	}

	/**
	 * Trata exceções genéricas não capturadas. Retorna 500 Internal Server Error.
	 */
	@ExceptionHandler(com.atelie.ecommerce.domain.affiliate.exception.AffiliateStatusNotAllowedException.class)
	public ResponseEntity<ErrorResponse> handleAffiliateStatusNotAllowed(
			com.atelie.ecommerce.domain.affiliate.exception.AffiliateStatusNotAllowedException exception,
			HttpServletRequest request) {
		return buildErrorResponse(HttpStatus.FORBIDDEN, "ACESSO_NEGADO_CRIADOR", exception.getMessage(), request);
	}

	@ExceptionHandler(com.atelie.ecommerce.domain.affiliate.exception.AffiliateAlreadyExistsException.class)
	public ResponseEntity<ErrorResponse> handleAffiliateAlreadyExists(
			com.atelie.ecommerce.domain.affiliate.exception.AffiliateAlreadyExistsException exception,
			HttpServletRequest request) {
		return buildErrorResponse(HttpStatus.UNPROCESSABLE_ENTITY, "CRIADOR_JA_EXISTE", exception.getMessage(), request);
	}

	@ExceptionHandler(com.atelie.ecommerce.domain.affiliate.exception.AffiliateInvalidStatusException.class)
	public ResponseEntity<ErrorResponse> handleAffiliateInvalidStatus(
			com.atelie.ecommerce.domain.affiliate.exception.AffiliateInvalidStatusException exception,
			HttpServletRequest request) {
		return buildErrorResponse(HttpStatus.BAD_REQUEST, "STATUS_CRIADOR_INVALIDO", exception.getMessage(), request);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> handleGenericException(Exception exception, HttpServletRequest request) {

		// Log detalhado para o desenvolvedor (no console/logs)
		log.error("Erro inesperado [{}]: {}", exception.getClass().getSimpleName(), exception.getMessage(), exception);

		if (errorLogService != null) {
			errorLogService.logSystemError(exception, request, resolvePrincipal());
		}

		ErrorResponse response = new ErrorResponse("about:blank", "Erro Interno do Servidor",
				HttpStatus.INTERNAL_SERVER_ERROR.value(),
				"Ocorreu um erro inesperado. Por favor, tente novamente mais tarde.", request.getRequestURI());

		error5xxCounter.increment();
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
	}


	private UserPrincipal resolvePrincipal() {
		try {
			org.springframework.security.core.Authentication auth =
					org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
			if (auth != null && auth.getPrincipal() instanceof UserPrincipal userPrincipal) {
				return userPrincipal;
			}
		} catch (Exception ignored) {
			// ignore
		}
		return null;
	}

	private void sendDatabaseOrStorageUnavailableAlert(String component, String reason) {
		if (staffNotificationService == null || alertDeduplicationService == null) {
			return;
		}
		String alertKey = "DATABASE_OR_STORAGE_UNAVAILABLE:" + component;
		if (!alertDeduplicationService.shouldSend(alertKey, com.atelie.ecommerce.application.service.notification.AlertDeduplicationService.P1_WINDOW,
				System.currentTimeMillis())) {
			return;
		}
		try {
			java.util.Map<String, Object> context = new java.util.HashMap<>();
			context.put("component", component == null ? "" : component);
			context.put("reason", reason == null ? "" : reason);
			staffNotificationService.notifyStaff(
					com.atelie.ecommerce.domain.notification.model.StaffNotificationType.DATABASE_OR_STORAGE_UNAVAILABLE, context);
		} catch (Exception ignored) {
		}
	}

	private void sendMethodNotAllowedScanAlert(String clientIp, String endpoint, String method) {
		if (staffNotificationService == null || alertDeduplicationService == null) {
			return;
		}
		String alertKey = "METHOD_NOT_ALLOWED_SCAN:" + (clientIp == null ? "NA" : clientIp);
		if (!alertDeduplicationService.shouldSend(alertKey, com.atelie.ecommerce.application.service.notification.AlertDeduplicationService.P3_WINDOW,
				System.currentTimeMillis())) {
			return;
		}
		try {
			java.util.Map<String, Object> context = new java.util.HashMap<>();
			context.put("client_ip", clientIp == null ? "" : clientIp);
			context.put("endpoint", endpoint == null ? "" : endpoint);
			context.put("method", method == null ? "" : method);
			staffNotificationService.notifyStaff(
					com.atelie.ecommerce.domain.notification.model.StaffNotificationType.METHOD_NOT_ALLOWED_SCAN, context);
		} catch (Exception ignored) {
		}
	}

	private String extractSqlState(Throwable throwable) {
		Throwable cursor = throwable;
		while (cursor != null) {
			if (cursor instanceof java.sql.SQLException sqlException) {
				return sqlException.getSQLState();
			}
			cursor = cursor.getCause();
		}
		return null;
	}
}

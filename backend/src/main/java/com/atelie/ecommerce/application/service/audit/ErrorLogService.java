package com.atelie.ecommerce.application.service.audit;

import java.io.PrintWriter;
import java.io.StringWriter;

import lombok.RequiredArgsConstructor;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Service;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditResource;

/**
 * Serviço responsável por registrar erros de sistema (exceções inesperadas e
 * falhas de integração) na tabela de auditoria, separando-os dos erros de
 * validação/negócio (4xx) que são causados pelo input do usuário.
 *
 * A persistência é protegida por try/catch para nunca mascarar a resposta HTTP
 * original nem causar loops.
 */
@Service
@RequiredArgsConstructor
public class ErrorLogService {

	private static final int MAX_DETAILS_LENGTH = 4000;

	private final AuditService auditService;

	/**
	 * Registra uma exceção inesperada (erro de sistema) como {@link AuditAction#ERROR}.
	 *
	 * @param ex        exceção capturada
	 * @param request   requisição HTTP em curso (pode ser null em contextos assíncronos)
	 * @param principal usuário autenticado (pode ser null)
	 */
	public void logSystemError(Exception exception, HttpServletRequest request, UserPrincipal principal) {
		try {
			String endpoint = "N/A";
			if (request != null) {
				endpoint = request.getMethod() + " " + request.getRequestURI();
			}
			String message = exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
			String stack = stackTraceToString(exception);
			String details = endpoint + " | " + message + "\n" + stack;
			if (details.length() > MAX_DETAILS_LENGTH) {
				details = details.substring(0, MAX_DETAILS_LENGTH);
			}
			auditService.log(AuditAction.ERROR, AuditResource.SYSTEM, null, details, principal);
		} catch (Exception ignored) {
			// Nunca propagar: o log de erro não pode mascarar a resposta original.
		}
	}

	/**
	 * Registra um aviso de sistema (ex.: integração degradada) como
	 * {@link AuditAction#WARN}, sem caracterizar erro fatal.
	 *
	 * @param message   mensagem descritiva
	 * @param request   requisição HTTP em curso (pode ser null)
	 * @param principal usuário autenticado (pode ser null)
	 */
	public void logSystemWarn(String message, HttpServletRequest request, UserPrincipal principal) {
		try {
			String endpoint = "N/A";
			if (request != null) {
				endpoint = request.getMethod() + " " + request.getRequestURI();
			}
			String details = endpoint + " | " + message;
			if (details.length() > MAX_DETAILS_LENGTH) {
				details = details.substring(0, MAX_DETAILS_LENGTH);
			}
			auditService.log(AuditAction.WARN, AuditResource.SYSTEM, null, details, principal);
		} catch (Exception ignored) {
			// Nunca propagar.
		}
	}

	private String stackTraceToString(Throwable throwable) {
		StringWriter stringWriter = new StringWriter();
		PrintWriter printWriter = new PrintWriter(stringWriter);
		throwable.printStackTrace(printWriter);
		return stringWriter.toString();
	}
}

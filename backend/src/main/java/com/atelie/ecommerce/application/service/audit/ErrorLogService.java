package com.atelie.ecommerce.application.service.audit;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Map;

import lombok.RequiredArgsConstructor;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Service;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditResource;

/**
 * Serviço responsável por registrar erros de sistema (exceções inesperadas e
 * falhas de integração) na tabela de auditoria, separando-os dos erros de
 * validação/negócio (4xx) causados pelo input do usuário.
 *
 * A persistência é protegida por try/catch para nunca mascarar a resposta HTTP
 * original nem causar loops.
 */
@Service
@RequiredArgsConstructor
public class ErrorLogService {

	private final AuditService auditService;

	/**
	 * Registra uma exceção inesperada (erro de sistema) como {@link AuditAction#ERROR}.
	 *
	 * @param exception exceção capturada
	 * @param request   requisição HTTP em curso (pode ser null em contextos assíncronos)
	 * @param principal usuário autenticado (pode ser null)
	 * @param extra     contexto adicional (orderId, customerEmail, etc.) — pode ser null
	 */
	public void logSystemError(Exception exception, HttpServletRequest request, UserPrincipal principal,
			Map<String, String> extra) {
		try {
			String endpoint = "N/A";
			String clientIp = "N/A";
			if (request != null) {
				endpoint = request.getMethod() + " " + request.getRequestURI();
				clientIp = resolveClientIp(request);
			}

			String userId = "anonymous";
			String userName = "Usuário anônimo";
			String userEmail = "N/A";
			String userPhone = "N/A";
			if (principal != null) {
				userId = principal.getId();
				userName = principal.getName();
				userEmail = principal.getEmail();
				userPhone = principal.getCellphone();
			}

			StringBuilder details = new StringBuilder();
			details.append("Endpoint: ").append(endpoint).append("\n");
			details.append("IP: ").append(clientIp).append("\n");
			details.append("Usuário: ").append(userName).append(" (").append(userId).append(")\n");
			details.append("E-mail: ").append(userEmail).append("\n");
			details.append("Telefone: ").append(userPhone).append("\n");
			if (extra != null && !extra.isEmpty()) {
				details.append("Contexto:\n");
				for (Map.Entry<String, String> entry : extra.entrySet()) {
					details.append("  ").append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
				}
			}
			String message = exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
			details.append("Mensagem: ").append(message).append("\n");
			details.append("Stacktrace:\n").append(stackTraceToString(exception));

			String userIdFinal = principal != null ? principal.getId() : "anonymous";
			String userNameFinal = principal != null ? principal.getName() : "Usuário anônimo";
			String userEmailFinal = principal != null ? principal.getEmail() : null;
			String userPhoneFinal = principal != null ? principal.getCellphone() : null;

			auditService.log(AuditAction.ERROR, AuditResource.SYSTEM, null, details.toString(),
					buildPrincipal(userIdFinal, userNameFinal, userEmailFinal, userPhoneFinal));
		} catch (Exception ignored) {
			// Nunca propagar: o log de erro não pode mascarar a resposta original.
		}
	}

	/**
	 * Sobrecarga para contextos sem extra.
	 */
	public void logSystemError(Exception exception, HttpServletRequest request, UserPrincipal principal) {
		logSystemError(exception, request, principal, null);
	}

	/**
	 * Registra um aviso de sistema (ex.: integração degradada) como
	 * {@link AuditAction#WARN}.
	 */
	public void logSystemWarn(String message, HttpServletRequest request, UserPrincipal principal) {
		try {
			String endpoint = "N/A";
			String clientIp = "N/A";
			if (request != null) {
				endpoint = request.getMethod() + " " + request.getRequestURI();
				clientIp = resolveClientIp(request);
			}
			String details = "Endpoint: " + endpoint + "\nIP: " + clientIp + "\nMensagem: " + message;
			String userId = principal != null ? principal.getId() : "anonymous";
			String userName = principal != null ? principal.getName() : "Usuário anônimo";
			String userEmail = principal != null ? principal.getEmail() : null;
			String userPhone = principal != null ? principal.getCellphone() : null;
			auditService.log(AuditAction.WARN, AuditResource.SYSTEM, null, details,
					buildPrincipal(userId, userName, userEmail, userPhone));
		} catch (Exception ignored) {
		}
	}

	private String resolveClientIp(HttpServletRequest request) {
		String forwarded = request.getHeader("X-Forwarded-For");
		if (forwarded != null && !forwarded.isBlank()) {
			return forwarded.split(",")[0].trim();
		}
		return request.getRemoteAddr();
	}

	private UserPrincipal buildPrincipal(String id, String name, String email, String phone) {
		// Reusa o principal original quando disponível para preservar authorities;
		// aqui cria um principal mínimo apenas para auditoria.
		return new UserPrincipal(id, name, email, null, null, true,
				java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_SYSTEM")),
				false, phone, null, null, null, null);
	}

	private String stackTraceToString(Throwable throwable) {
		StringWriter stringWriter = new StringWriter();
		PrintWriter printWriter = new PrintWriter(stringWriter);
		throwable.printStackTrace(printWriter);
		return stringWriter.toString();
	}
}

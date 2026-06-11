package com.atelie.ecommerce.domain.common.validation;

import java.util.regex.Pattern;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.safety.Safelist;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.exception.InvalidEntityException;

/**
 * Utilitário centralizado para validações de segurança em nível de
 * aplicação/serviço.
 */
@Component
public class SecurityValidator {

	private static final Pattern SQL_PATTERN = Pattern.compile(
			"(\\b(SELECT|INSERT|UPDATE|DELETE|DROP|UNION|ALTER|CREATE|TRUNCATE)\\b)|(\\b(OR|AND)\\b\\s+\\d+\\s*=\\s*\\d+)|(--)|(\\b(WAITFOR|BENCHMARK|SLEEP)\\b)",
			Pattern.CASE_INSENSITIVE);
	private static final Pattern XSS_PATTERN = Pattern.compile(
			"(<script|javascript:|on\\w+\\s*=|<iframe|<object|<embed|<link|<meta|<form|<input|<button|<textarea|<select|<option|<table|<tr|<td|<div|<span|<a|<img|<svg|</script>|</iframe>|</object>|</embed>|</link>|</meta>|</form>|</input>|</button>|</textarea>|</select>|</option>|</table>|</tr>|</td>|</div>|</span>|</a>|</img>|</svg>)",
			Pattern.CASE_INSENSITIVE);
	private static final Pattern PATH_TRAVERSAL_PATTERN = Pattern
			.compile("(\\.\\./|\\.\\.\\\\ |%2e%2e%2f|%2e%2e/|\\.\\.%2f|%2e%2e%5c)", Pattern.CASE_INSENSITIVE);
	private static final Pattern NULL_BYTE_PATTERN = Pattern.compile("(%00|\\u0000)", Pattern.CASE_INSENSITIVE);

	/** Valida um campo individual contra vetores de ataque comuns. */
	public void validateField(String fieldName, String value, boolean allowXss, boolean sqli, boolean path) {
		if (value == null || value.isBlank())
			return;

		if (sqli && SQL_PATTERN.matcher(value).find()) {
			throw new InvalidEntityException(fieldName + " contém caracteres inválidos (SQL Injection detectado)");
		}
		if (!allowXss && XSS_PATTERN.matcher(value).find()) {
			throw new InvalidEntityException(fieldName + " contém caracteres inválidos (XSS detectado)");
		}
		if (path && PATH_TRAVERSAL_PATTERN.matcher(value).find()) {
			throw new InvalidEntityException(fieldName + " contém caracteres inválidos (Path Traversal detectado)");
		}
		if (path && NULL_BYTE_PATTERN.matcher(value).find()) {
			throw new InvalidEntityException(fieldName + " contém caracteres inválidos (Null Byte detectado)");
		}
	}

	/**
	 * Sanitiza HTML removendo tags perigosas e mantendo apenas um subconjunto
	 * seguro.
	 */
	public String sanitizeHtml(String value) {
		if (value == null)
			return null;
		// prettyPrint(false): saída compacta, sem \n/indentação entre os blocos. Com o
		// pretty-print padrão do Jsoup, esses \n eram renderizados como saltos extras na
		// store (white-space) — dobrando o espaçamento dos parágrafos.
		return Jsoup.clean(value, "", Safelist.basic(), new Document.OutputSettings().prettyPrint(false));
	}
}

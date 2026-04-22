package com.atelie.ecommerce.domain.provider;

import java.util.Iterator;

import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.SimpleEvaluationContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class RuleMatcher {

	private final ObjectMapper mapper = new ObjectMapper();
	private final ExpressionParser parser = new SpelExpressionParser();

 public RuleMatch matches(RouteContext context, String matchJson) {
		try {
			if (matchJson == null || matchJson.isBlank()) {
				return new RuleMatch(false, "empty_rule");
			}

			JsonNode root = mapper.readTree(matchJson);

			// 1. SpEL (Modo Seguro - Read Only)
			if (root.hasNonNull("expression")) {
				String expressionString = root.get("expression").asText();

				if (expressionString == null || expressionString.isBlank()) {
					return new RuleMatch(false, "empty_expression");
				}

				// BLINDAGEM: SimpleEvaluationContext impede execução de métodos arbitrários
				SimpleEvaluationContext evalContext = SimpleEvaluationContext.forReadOnlyDataBinding()
						.withRootObject(context != null ? context : new Object()) // Define #ctx como raiz
						.build();

				// Disponibiliza a variável #ctx explicitamente também
				if (context != null) {
					evalContext.setVariable("ctx", context);
				}

				Expression expression = parser.parseExpression(expressionString);
				Boolean result = expression.getValue(evalContext, Boolean.class);

				if (Boolean.TRUE.equals(result))
					return new RuleMatch(true, "spel_matched");
				else
					return new RuleMatch(false, "spel_mismatch");
			}

			// 2. Legado (Retrocompatibilidade)
			if (root.hasNonNull("country")) {
				String country = root.get("country").asText();
 if (context.country() == null || !country.equalsIgnoreCase(context.country())) {
					return new RuleMatch(false, "country_mismatch");
				}
			}

			if (root.hasNonNull("cep_prefix") && root.get("cep_prefix").isArray()) {
				boolean prefixMatch = false;
 String ctxCep = context.cep() != null ? context.cep().replaceAll("\\D+", "") : "";
				Iterator<JsonNode> elements = root.get("cep_prefix").elements();
				while (elements.hasNext()) {
					if (ctxCep.startsWith(elements.next().asText())) {
						prefixMatch = true;
						break;
					}
				}
				if (!prefixMatch)
					return new RuleMatch(false, "cep_prefix_mismatch");
			}

			if (root.hasNonNull("min_total")) {
				double minTotal = root.get("min_total").asDouble();
 if (context.cartTotal() == null || context.cartTotal().doubleValue() < minTotal) {
					return new RuleMatch(false, "min_total_mismatch");
				}
			}

			return new RuleMatch(true, "legacy_matched");

        } catch (Exception exception) {
            return new RuleMatch(false, "invalid_match_json");
        }
	}
}

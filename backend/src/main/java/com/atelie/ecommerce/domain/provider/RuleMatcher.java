package com.atelie.ecommerce.domain.provider;

import java.math.BigDecimal;
import java.util.Iterator;

import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Evaluates routing rules against a RouteContext. Supports two modes:
 * 1. SpEL expressions (safe, restricted type list) via the "expression" field
 * 2. Legacy JSON matching via country, cep_prefix, and min_total fields
 */
public class RuleMatcher {

	private final ObjectMapper mapper = new ObjectMapper();
	private final ExpressionParser parser = new SpelExpressionParser();

	/**
	 * Evaluates a match rule against the given routing context.
	 * Returns a RuleMatch indicating whether the rule matched and the reason.
	 *
	 * @param context the routing context containing country, cep, cartTotal, etc.
	 * @param matchJson the JSON string representing the match rule
	 * @return RuleMatch with matched=true/false and a reason string
	 */
	public RuleMatch matches(RouteContext context, String matchJson) {
		try {
			if (matchJson == null || matchJson.isBlank()) {
				return new RuleMatch(false, "empty_rule");
			}

			JsonNode root = mapper.readTree(matchJson);

			// 1. SpEL (Safe Mode - Restricted TypeLocator prevents arbitrary class loading)
			if (root.hasNonNull("expression")) {
				String expressionString = root.get("expression").asText();

				if (expressionString == null || expressionString.isBlank()) {
					return new RuleMatch(false, "empty_expression");
				}

				StandardEvaluationContext evalContext = new StandardEvaluationContext();
				evalContext.setTypeLocator(typeName -> {
					switch (typeName) {
						case "java.math.BigDecimal":
							return BigDecimal.class;
						case "java.lang.String":
							return String.class;
						case "java.lang.Integer":
							return Integer.class;
						case "java.lang.Boolean":
							return Boolean.class;
						case "java.util.Map":
							return java.util.Map.class;
						case "java.util.List":
							return java.util.List.class;
						default:
							throw new IllegalArgumentException(
								"Type not allowed in SpEL expression: " + typeName);
					}
				});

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

			// 2. Legacy (Backward Compatibility)
			if (context == null) {
				return new RuleMatch(false, "null_context");
			}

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

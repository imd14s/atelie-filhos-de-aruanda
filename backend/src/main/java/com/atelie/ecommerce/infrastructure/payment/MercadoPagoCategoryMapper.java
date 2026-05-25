package com.atelie.ecommerce.infrastructure.payment;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

/**
 * Maps domestic product category names to Mercado Pago category IDs.
 * Uses keyword-based matching: the first matching keyword wins.
 * Falls back to "others" when no keyword matches or input is invalid/suspicious.
 */
@Component
public class MercadoPagoCategoryMapper {

    private static final String DEFAULT_CATEGORY = "others";

    private static final int MAX_NAME_LENGTH = 255;

    private final Map<String, String> keywordToMpCategory;

    public MercadoPagoCategoryMapper() {
        keywordToMpCategory = new LinkedHashMap<>();

        Set<String> homeKeywords = Set.of(
                "vela", "incens", "orixá", "orixa", "imagem", "santo",
                "guia", "proteção", "protecao", "colar", "contas",
                "terço", "terco", "pomba", "gira", "patuá", "patua",
                "defumação", "defumacao", "banho", "erva", "amaci",
                "ferramenta", "ogui", "ogum",
                "congá", "conga", "assentamento", "bacia",
                "alfange", "espada", "coroa", "cachimbo",
                "atabaque", "agogô", "agogo", "xequerê", "xequere",
                "maraca", "adarrum");
        homeKeywords.forEach(keyword -> keywordToMpCategory.put(keyword, "home"));

        Set<String> servicesKeywords = Set.of(
                "consulta", "espiritual", "passes",
                "curso", "workshop", "aula", "formação", "formacao",
                "cobrança", "cobranca", "oferta", "despacho",
                "ebó", "ebo", "trabalho", "firma",
                "umbanda", "candomblé", "candomble", "kardec",
                "quimbanda", "esoter", "mediún", "mediun",
                "sessão", "sessao");
        servicesKeywords.forEach(keyword -> keywordToMpCategory.put(keyword, "services"));
    }

    /**
     * Maps a domestic category to a Mercado Pago category ID.
     * Tries keyword matching on the category name first, then on the category ID.
     * Returns "others" when no match is found or input is invalid.
     */
    public String map(String domesticCategoryId, String domesticCategoryName) {
        String name = sanitize(domesticCategoryName);
        if (name != null) {
            String result = matchKeyword(name);
            if (result != null) {
                return result;
            }
        }

        String id = sanitize(domesticCategoryId);
        if (id != null) {
            String result = matchKeyword(id);
            if (result != null) {
                return result;
            }
        }

        return DEFAULT_CATEGORY;
    }

    /**
     * Sanitizes input: trims, checks for null/empty/excessive length/suspicious chars.
     * Returns null if input is invalid or suspicious.
     */
    private String sanitize(String input) {
        if (input == null) {
            return null;
        }
        String trimmed = input.trim();
        if (trimmed.isEmpty() || trimmed.length() > MAX_NAME_LENGTH) {
            return null;
        }
        if (containsInvalidCharacters(trimmed)) {
            return null;
        }
        return trimmed;
    }

    /**
     * Detects suspicious characters that indicate injection or malformed input.
     */
    private boolean containsInvalidCharacters(String value) {
        for (int charIndex = 0; charIndex < value.length(); charIndex++) {
            char currentChar = value.charAt(charIndex);
            if (currentChar == '<' || currentChar == '>' || currentChar == '\0'
                    || currentChar == '\n' || currentChar == '\r') {
                return true;
            }
        }
        return false;
    }

    /**
     * Matches the first keyword found in the normalized input string.
     * Normalization: lowercase + unaccented for accent-insensitive matching.
     */
    private String matchKeyword(String input) {
        String normalized = normalize(input);
        for (Map.Entry<String, String> entry : keywordToMpCategory.entrySet()) {
            if (normalized.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    /**
     * Normalizes string for keyword matching: lowercase and strip accents.
     */
    private String normalize(String input) {
        String lowered = input.toLowerCase();
        String unaccented = lowered
                .replace("á", "a").replace("à", "a").replace("ã", "a").replace("â", "a")
                .replace("é", "e").replace("è", "e").replace("ê", "e")
                .replace("í", "i").replace("ì", "i").replace("î", "i")
                .replace("ó", "o").replace("ò", "o").replace("õ", "o").replace("ô", "o")
                .replace("ú", "u").replace("ù", "u").replace("û", "u")
                .replace("ç", "c")
                .replace("ñ", "n");
        return unaccented;
    }
}

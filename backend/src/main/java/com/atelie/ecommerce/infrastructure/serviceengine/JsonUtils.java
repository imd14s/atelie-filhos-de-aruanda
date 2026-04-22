package com.atelie.ecommerce.infrastructure.serviceengine;


import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;
public class JsonUtils {

    private static final ObjectMapper mapper = new ObjectMapper();

    @SuppressWarnings("unchecked")
    public static Map<String, Object> toMap(String json) {
        try {
            return mapper.readValue(json, Map.class);
        } catch (Exception e) {
            return Map.of();
        }
    }
}

package com.atelie.ecommerce.application.service.config;


import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.atelie.ecommerce.domain.service.model.ServiceRoutingRule;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.atelie.ecommerce.domain.service.port.ServiceRoutingRuleGateway;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
@Service
@RequiredArgsConstructor
public class ServiceRoutingRuleService {

    private final ServiceRoutingRuleGateway gateway;
    private final ExpressionParser parser = new SpelExpressionParser();
    private final ObjectMapper mapper = new ObjectMapper();

    @Transactional(readOnly = true)
    public List<ServiceRoutingRule> listAll(ServiceType type) {
        if (type != null) {
            return gateway.findByServiceTypeAndEnabledOrderByPriorityAsc(type, true);
        } else {
            return gateway.findAll();
        }
    }

    @Transactional
    public ServiceRoutingRule create(ServiceType serviceType, String matchJson, Integer priority, boolean enabled) {
        validateSpel(matchJson);

        ServiceRoutingRule rule = new ServiceRoutingRule(
                null,
                serviceType,
                "", // providerCode is not provided in create payload?
                enabled,
                priority,
                matchJson,
                null,
                null,
                null
        );

        ServiceRoutingRule saved = gateway.save(rule);
        gateway.refresh();
        return saved;
    }

    @Transactional
    public Optional<ServiceRoutingRule> update(UUID ruleId, ServiceType serviceType, String matchJson, Integer priority, boolean enabled) {
        return gateway.findById(ruleId).map(existing -> {
            validateSpel(matchJson);

            ServiceRoutingRule updated = new ServiceRoutingRule(
                    existing.id(),
                    serviceType,
                    existing.providerCode(),
                    enabled,
                    priority,
                    matchJson,
                    existing.behaviorJson(),
                    existing.createdAt(),
                    null // update set by gateway
            );

            ServiceRoutingRule saved = gateway.save(updated);
            gateway.refresh();
            return saved;
        });
    }

    @Transactional
    public void delete(UUID ruleId) {
        gateway.deleteById(ruleId);
        gateway.refresh();
    }

    private void validateSpel(String json) {
        try {
            if (json == null || json.isBlank()) return;
            JsonNode root = mapper.readTree(json);
            if (root.hasNonNull("expression")) {
                String expr = root.get("expression").asText();
                parser.parseExpression(expr);
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("Erro de Sintaxe SpEL ou JSON: " + e.getMessage());
        }
    }
}

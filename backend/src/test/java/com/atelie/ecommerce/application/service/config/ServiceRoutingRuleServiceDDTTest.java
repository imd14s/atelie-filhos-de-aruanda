package com.atelie.ecommerce.application.service.config;

import com.atelie.ecommerce.domain.service.model.ServiceRoutingRule;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.atelie.ecommerce.domain.service.port.ServiceRoutingRuleGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("[DDT] ServiceRoutingRuleService - Data-Driven Tests")
class ServiceRoutingRuleServiceDDTTest {

    @Mock
    private ServiceRoutingRuleGateway gateway;

    @InjectMocks
    private ServiceRoutingRuleService serviceRoutingRuleService;

    @BeforeEach
    void setUp() {
    }

    @Test
    @DisplayName("[CF] List rules by type should return filtered rules")
    void list_ByType_ShouldReturnFiltered() {
        ServiceRoutingRule rule1 = new ServiceRoutingRule(
            UUID.randomUUID(), ServiceType.PAYMENT, "MERCADOPAGO", true, 1,
            "{\"country\":\"BR\"}", null, LocalDateTime.now(), null
        );
        ServiceRoutingRule rule2 = new ServiceRoutingRule(
            UUID.randomUUID(), ServiceType.PAYMENT, "STRIPE", true, 2,
            "{\"country\":\"US\"}", null, LocalDateTime.now(), null
        );

        when(gateway.findByServiceTypeAndEnabledOrderByPriorityAsc(ServiceType.PAYMENT, true))
            .thenReturn(List.of(rule1, rule2));

        List<ServiceRoutingRule> result = serviceRoutingRuleService.list(ServiceType.PAYMENT);

        assertEquals(2, result.size());
        verify(gateway).findByServiceTypeAndEnabledOrderByPriorityAsc(ServiceType.PAYMENT, true);
    }

    @Test
    @DisplayName("[CF] List all rules when type is null should return all")
    void list_All_ShouldReturnAll() {
        ServiceRoutingRule rule1 = new ServiceRoutingRule(
            UUID.randomUUID(), ServiceType.PAYMENT, "MERCADOPAGO", true, 1,
            "{\"country\":\"BR\"}", null, LocalDateTime.now(), null
        );
        ServiceRoutingRule rule2 = new ServiceRoutingRule(
            UUID.randomUUID(), ServiceType.SHIPPING, "CORREIOS", true, 1,
            "{\"weight\":\">5\"}", null, LocalDateTime.now(), null
        );

        when(gateway.findAll()).thenReturn(List.of(rule1, rule2));

        List<ServiceRoutingRule> result = serviceRoutingRuleService.list(null);

        assertEquals(2, result.size());
        verify(gateway).findAll();
    }

    @Test
    @DisplayName("[CF] Create valid rule should succeed")
    void create_ValidRule_ShouldSucceed() {
        String matchJson = "{\"country\":\"BR\"}";
        
        ServiceRoutingRule savedRule = new ServiceRoutingRule(
            UUID.randomUUID(), ServiceType.PAYMENT, "", true, 1,
            matchJson, null, LocalDateTime.now(), null
        );

        when(gateway.save(any(ServiceRoutingRule.class))).thenReturn(savedRule);
        doNothing().when(gateway).refresh();

        ServiceRoutingRule result = serviceRoutingRuleService.create(
            ServiceType.PAYMENT, matchJson, 1, true
        );

        assertNotNull(result);
        assertEquals(ServiceType.PAYMENT, result.serviceType());
        assertTrue(result.enabled());
        verify(gateway).save(any(ServiceRoutingRule.class));
    }

    @Test
    @DisplayName("[FE] Create rule with invalid SpEL should throw exception")
    void create_InvalidSpel_ShouldThrowException() {
        String invalidJson = "{\"expression\":\"invalid[spel\"}";

        assertThrows(IllegalArgumentException.class, () -> {
            serviceRoutingRuleService.create(ServiceType.PAYMENT, invalidJson, 1, true);
        });
    }

    @Test
    @DisplayName("[CF] Update existing rule should succeed")
    void update_ExistingRule_ShouldSucceed() {
        UUID ruleId = UUID.randomUUID();
        String matchJson = "{\"country\":\"US\"}";
        
        ServiceRoutingRule existingRule = new ServiceRoutingRule(
            ruleId, ServiceType.PAYMENT, "MERCADOPAGO", true, 1,
            "{\"country\":\"BR\"}", null, LocalDateTime.now(), null
        );
        
        ServiceRoutingRule updatedRule = new ServiceRoutingRule(
            ruleId, ServiceType.PAYMENT, "MERCADOPAGO", false, 2,
            matchJson, null, LocalDateTime.now(), LocalDateTime.now()
        );

        when(gateway.findById(ruleId)).thenReturn(Optional.of(existingRule));
        when(gateway.save(any(ServiceRoutingRule.class))).thenReturn(updatedRule);
        doNothing().when(gateway).refresh();

        Optional<ServiceRoutingRule> result = serviceRoutingRuleService.update(
            ruleId, ServiceType.PAYMENT, matchJson, 2, false
        );

        assertTrue(result.isPresent());
        assertFalse(result.get().enabled());
    }

    @Test
    @DisplayName("[FE] Update non-existing rule should return empty")
    void update_NonExistingRule_ShouldReturnEmpty() {
        UUID randomId = UUID.randomUUID();
        
        when(gateway.findById(randomId)).thenReturn(Optional.empty());

        Optional<ServiceRoutingRule> result = serviceRoutingRuleService.update(
            randomId, ServiceType.PAYMENT, "{\"country\":\"BR\"}", 1, true
        );

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("[CF] Delete existing rule should succeed")
    void delete_ExistingRule_ShouldSucceed() {
        UUID ruleId = UUID.randomUUID();

        doNothing().when(gateway).deleteById(ruleId);
        doNothing().when(gateway).refresh();

        assertDoesNotThrow(() -> serviceRoutingRuleService.delete(ruleId));
        verify(gateway).deleteById(ruleId);
    }

    @Test
    @DisplayName("[BC] Empty list should return empty")
    void list_EmptyList_ShouldReturnEmpty() {
        when(gateway.findByServiceTypeAndEnabledOrderByPriorityAsc(ServiceType.PAYMENT, true))
            .thenReturn(List.of());

        List<ServiceRoutingRule> result = serviceRoutingRuleService.list(ServiceType.PAYMENT);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("[BC] Create with null JSON should succeed (no validation)")
    void create_NullJson_ShouldSucceed() {
        ServiceRoutingRule savedRule = new ServiceRoutingRule(
            UUID.randomUUID(), ServiceType.PAYMENT, "", true, 1,
            null, null, LocalDateTime.now(), null
        );

        when(gateway.save(any(ServiceRoutingRule.class))).thenReturn(savedRule);
        doNothing().when(gateway).refresh();

        ServiceRoutingRule result = serviceRoutingRuleService.create(
            ServiceType.PAYMENT, null, 1, true
        );

        assertNotNull(result);
    }
}
package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.marketing.gateway.AbandonedCartGateway;
import com.atelie.ecommerce.domain.marketing.model.AbandonedCartConfig;
import com.atelie.ecommerce.domain.marketing.model.CartMetadata;
import com.atelie.ecommerce.domain.marketing.model.CartTrigger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AbandonedCartServiceDDTTest {

    @Mock
    private AbandonedCartGateway abandonedCartGateway;

    private AbandonedCartService abandonedCartService;

    @BeforeEach
    void setUp() {
        abandonedCartService = new AbandonedCartService(abandonedCartGateway);
    }

    @Test
    @DisplayName("[CF] Get config with existing data")
    void getConfig_WithExistingData() {
        UUID configId = UUID.randomUUID();
        List<CartTrigger> triggers = List.of(new CartTrigger(60, "template-1", true));
        CartMetadata metadata = new CartMetadata(3, 7, "abandoned-cart");
        
        AbandonedCartConfig existingConfig = new AbandonedCartConfig();
        existingConfig.setId(configId);
        existingConfig.setEnabled(true);
        existingConfig.setTriggers(new ArrayList<>(triggers));
        existingConfig.setMetadata(metadata);
        
        when(abandonedCartGateway.findFirst()).thenReturn(Optional.of(existingConfig));

        AbandonedCartConfig result = abandonedCartService.getConfig();

        assertNotNull(result);
        assertTrue(result.getEnabled());
        assertEquals(1, result.getTriggers().size());
    }

    @Test
    @DisplayName("[CF] Get config - fallback when empty")
    void getConfig_FallbackWhenEmpty() {
        when(abandonedCartGateway.findFirst()).thenReturn(Optional.empty());

        AbandonedCartConfig result = abandonedCartService.getConfig();

        assertNotNull(result);
        assertFalse(result.getEnabled());
        assertTrue(result.getTriggers().isEmpty());
    }

    @Test
    @DisplayName("[CF] Update config with valid data")
    void updateConfig_WithValidData() {
        UUID configId = UUID.randomUUID();
        List<CartTrigger> triggers = List.of(new CartTrigger(60, "template-1", true));
        CartMetadata metadata = new CartMetadata(3, 7, "abandoned-cart");
        
        AbandonedCartConfig inputConfig = new AbandonedCartConfig();
        inputConfig.setId(configId);
        inputConfig.setEnabled(true);
        inputConfig.setTriggers(new ArrayList<>(triggers));
        inputConfig.setMetadata(metadata);
        inputConfig.setUpdatedAt(LocalDateTime.now());
        
        when(abandonedCartGateway.save(any(AbandonedCartConfig.class))).thenAnswer(inv -> inv.getArgument(0));

        AbandonedCartConfig result = abandonedCartService.updateConfig(inputConfig);

        assertNotNull(result);
        verify(abandonedCartGateway, times(1)).deleteAll();
        verify(abandonedCartGateway, times(1)).save(any(AbandonedCartConfig.class));
    }

    @Test
    @DisplayName("[BC] Update config with empty triggers")
    void updateConfig_WithEmptyTriggers() {
        UUID configId = UUID.randomUUID();
        CartMetadata metadata = new CartMetadata(0, 0, "");
        
        AbandonedCartConfig inputConfig = new AbandonedCartConfig();
        inputConfig.setId(configId);
        inputConfig.setEnabled(false);
        inputConfig.setTriggers(new ArrayList<>());
        inputConfig.setMetadata(metadata);
        
        when(abandonedCartGateway.save(any(AbandonedCartConfig.class))).thenAnswer(inv -> inv.getArgument(0));

        AbandonedCartConfig result = abandonedCartService.updateConfig(inputConfig);

        assertNotNull(result);
        verify(abandonedCartGateway).save(any(AbandonedCartConfig.class));
    }

    @Test
    @DisplayName("[BC] Update config with multiple triggers")
    void updateConfig_WithMultipleTriggers() {
        UUID configId = UUID.randomUUID();
        List<CartTrigger> triggers = List.of(
            new CartTrigger(30, "template-1", true),
            new CartTrigger(60, "template-2", true),
            new CartTrigger(120, "template-3", false)
        );
        CartMetadata metadata = new CartMetadata(5, 14, "multi-stage");
        
        AbandonedCartConfig inputConfig = new AbandonedCartConfig();
        inputConfig.setId(configId);
        inputConfig.setEnabled(true);
        inputConfig.setTriggers(new ArrayList<>(triggers));
        inputConfig.setMetadata(metadata);
        
        when(abandonedCartGateway.save(any(AbandonedCartConfig.class))).thenAnswer(inv -> inv.getArgument(0));

        AbandonedCartConfig result = abandonedCartService.updateConfig(inputConfig);

        assertNotNull(result);
        assertEquals(3, result.getTriggers().size());
    }

    @Test
    @DisplayName("[BC] Update config with max reminders")
    void updateConfig_WithMaxReminders() {
        UUID configId = UUID.randomUUID();
        List<CartTrigger> triggers = List.of(new CartTrigger(1440, "template-max", true));
        CartMetadata metadata = new CartMetadata(10, 30, "max-campaign");
        
        AbandonedCartConfig inputConfig = new AbandonedCartConfig();
        inputConfig.setId(configId);
        inputConfig.setEnabled(true);
        inputConfig.setTriggers(new ArrayList<>(triggers));
        inputConfig.setMetadata(metadata);
        
        when(abandonedCartGateway.save(any(AbandonedCartConfig.class))).thenAnswer(inv -> inv.getArgument(0));

        AbandonedCartConfig result = abandonedCartService.updateConfig(inputConfig);

        assertNotNull(result);
        assertEquals(10, result.getMetadata().maxReminders());
    }
}
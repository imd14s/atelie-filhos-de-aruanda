package com.atelie.ecommerce.domain.notification;

import com.atelie.ecommerce.domain.notification.model.StaffNotificationConfig;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class StaffNotificationDDTTest {

    @Test
    void staffNotificationType_ORDER_PLACED_HasDescription() {
        StaffNotificationType type = StaffNotificationType.ORDER_PLACED;

        assertNotNull(type.getDescription());
        assertEquals("Novo Pedido Realizado", type.getDescription());
    }

    @Test
    void staffNotificationType_ORDER_CANCELLED_HasDescription() {
        StaffNotificationType type = StaffNotificationType.ORDER_CANCELLED;

        assertNotNull(type.getDescription());
        assertEquals("Pedido Cancelado", type.getDescription());
    }

    @Test
    void staffNotificationType_NEW_BLOG_COMMENT_HasDescription() {
        StaffNotificationType type = StaffNotificationType.NEW_BLOG_COMMENT;

        assertNotNull(type.getDescription());
        assertEquals("Novo Comentário no Blog", type.getDescription());
    }

    @Test
    void staffNotificationType_NEW_PRODUCT_REVIEW_HasDescription() {
        StaffNotificationType type = StaffNotificationType.NEW_PRODUCT_REVIEW;

        assertNotNull(type.getDescription());
        assertEquals("Nova Avaliação de Produto", type.getDescription());
    }

    @Test
    void staffNotificationConfig_Builder_CreatesInstance() {
        UUID id = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        StaffNotificationConfig config = StaffNotificationConfig.builder()
                .id(id)
                .userId(userId)
                .eventType(StaffNotificationType.ORDER_PLACED)
                .enabled(true)
                .build();

        assertNotNull(config);
        assertEquals(id, config.getId());
        assertEquals(userId, config.getUserId());
        assertEquals(StaffNotificationType.ORDER_PLACED, config.getEventType());
        assertTrue(config.isEnabled());
    }

    @Test
    void staffNotificationConfig_Setters_ModifyValues() {
        StaffNotificationConfig config = StaffNotificationConfig.builder()
                .enabled(false)
                .build();

        assertFalse(config.isEnabled());

        config.setEnabled(true);

        assertTrue(config.isEnabled());
    }

    @Test
    void staffNotificationConfig_AllArgsConstructor() {
        UUID id = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        StaffNotificationConfig config = new StaffNotificationConfig(
                id, userId, StaffNotificationType.ORDER_PLACED, true, null, null);

        assertEquals(id, config.getId());
        assertEquals(userId, config.getUserId());
    }
}
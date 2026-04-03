package com.atelie.ecommerce.domain.notification.repository;

import com.atelie.ecommerce.domain.notification.model.StaffNotificationConfig;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Interface de repositório para configurações de notificações de staff.
 */
public interface StaffNotificationRepository {
    List<StaffNotificationConfig> findByUserId(UUID userId);
    List<StaffNotificationConfig> findByEventTypeAndEnabled(StaffNotificationType eventType, boolean enabled);
    Optional<StaffNotificationConfig> findByUserIdAndEventType(UUID userId, StaffNotificationType eventType);
    StaffNotificationConfig save(StaffNotificationConfig config);
}

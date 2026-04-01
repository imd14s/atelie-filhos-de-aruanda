package com.atelie.ecommerce.infrastructure.persistence.notification;

import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface JpaStaffNotificationConfigRepository extends JpaRepository<StaffNotificationConfigEntity, UUID> {
    List<StaffNotificationConfigEntity> findByUserId(UUID userId);
    List<StaffNotificationConfigEntity> findByEventTypeAndEnabled(StaffNotificationType eventType, boolean enabled);
    Optional<StaffNotificationConfigEntity> findByUserIdAndEventType(UUID userId, StaffNotificationType eventType);
}

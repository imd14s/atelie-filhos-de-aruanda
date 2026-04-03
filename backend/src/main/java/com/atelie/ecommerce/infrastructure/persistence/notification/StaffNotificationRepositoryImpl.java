package com.atelie.ecommerce.infrastructure.persistence.notification;

import com.atelie.ecommerce.domain.notification.model.StaffNotificationConfig;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;
import com.atelie.ecommerce.domain.notification.repository.StaffNotificationRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implementação de infraestrutura do repositório de notificações de staff.
 */
@Repository
@RequiredArgsConstructor
public class StaffNotificationRepositoryImpl implements StaffNotificationRepository {

    private final JpaStaffNotificationConfigRepository jpaRepository;

    @Override
    public List<StaffNotificationConfig> findByUserId(UUID userId) {
        return jpaRepository.findByUserId(userId).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<StaffNotificationConfig> findByEventTypeAndEnabled(StaffNotificationType eventType, boolean enabled) {
        return jpaRepository.findByEventTypeAndEnabled(eventType, enabled).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<StaffNotificationConfig> findByUserIdAndEventType(UUID userId, StaffNotificationType eventType) {
        return jpaRepository.findByUserIdAndEventType(userId, eventType)
                .map(this::toDomain);
    }

    @Override
    public StaffNotificationConfig save(StaffNotificationConfig config) {
        StaffNotificationConfigEntity entity = toEntity(config);
        return toDomain(jpaRepository.save(entity));
    }

    private StaffNotificationConfig toDomain(StaffNotificationConfigEntity entity) {
        if (entity == null) return null;
        return StaffNotificationConfig.builder()
                .id(entity.getId())
                .userId(entity.getUser() != null ? entity.getUser().getId() : null)
                .eventType(entity.getEventType())
                .enabled(entity.isEnabled())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private StaffNotificationConfigEntity toEntity(StaffNotificationConfig domain) {
        if (domain == null) return null;
        StaffNotificationConfigEntity entity = new StaffNotificationConfigEntity();
        entity.setId(domain.getId());
        
        if (domain.getUserId() != null) {
            UserEntity user = new UserEntity();
            user.setId(domain.getUserId());
            entity.setUser(user);
        }
        
        entity.setEventType(domain.getEventType());
        entity.setEnabled(domain.isEnabled());
        return entity;
    }
}

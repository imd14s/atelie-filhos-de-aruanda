package com.atelie.ecommerce.application.service.notification;

import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationConfig;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.notification.JpaStaffNotificationConfigRepository;
import com.atelie.ecommerce.infrastructure.persistence.notification.StaffNotificationConfigEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class StaffNotificationService {

    private final JpaStaffNotificationConfigRepository repository;
    private final CommunicationService communicationService;

    @Transactional(readOnly = true)
    public void notifyStaff(StaffNotificationType type, Map<String, Object> context) {
        log.info("Processando notificação de staff para evento: {}", type);

        List<StaffNotificationConfigEntity> configs = repository.findByEventTypeAndEnabled(type, true);

        AutomationType automationType = mapToAutomationType(type);
        if (automationType == null) {
            log.warn("Tipo de automação não encontrado para o evento de staff: {}", type);
            return;
        }

        for (StaffNotificationConfigEntity config : configs) {
            String recipientEmail = config.getUser().getEmail();
            log.debug("Enviando alerta de staff para: {}", recipientEmail);
            communicationService.sendAutomation(automationType, recipientEmail, context);
        }
    }

    @Transactional
    public void updateConfigs(String userId, List<StaffNotificationConfig> newConfigs) {
        for (StaffNotificationConfig config : newConfigs) {
            StaffNotificationConfigEntity entity = repository.findByUserIdAndEventType(
                    UUID.fromString(userId), config.getEventType())
                    .orElseGet(() -> {
                        StaffNotificationConfigEntity newEntity = new StaffNotificationConfigEntity();
                        newEntity.setId(UUID.randomUUID());
                        UserEntity user = new UserEntity();
                        user.setId(UUID.fromString(userId));
                        newEntity.setUser(user);
                        newEntity.setEventType(config.getEventType());
                        return newEntity;
                    });

            entity.setEnabled(config.isEnabled());
            repository.save(entity);
        }
    }

    @Transactional(readOnly = true)
    public List<StaffNotificationConfig> getConfigsByUserId(String userId) {
        return repository.findByUserId(UUID.fromString(userId)).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    private AutomationType mapToAutomationType(StaffNotificationType type) {
        return switch (type) {
            case ORDER_PLACED -> AutomationType.STAFF_ORDER_PLACED;
            case ORDER_CANCELLED -> AutomationType.STAFF_ORDER_CANCELLED;
            case NEW_BLOG_COMMENT -> AutomationType.STAFF_BLOG_COMMENT;
            case NEW_PRODUCT_REVIEW -> AutomationType.STAFF_PRODUCT_REVIEW;
        };
    }

    private StaffNotificationConfig toDomain(StaffNotificationConfigEntity entity) {
        return StaffNotificationConfig.builder()
                .id(entity.getId().toString())
                .userId(entity.getUser().getId().toString())
                .eventType(entity.getEventType())
                .enabled(entity.isEnabled())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}

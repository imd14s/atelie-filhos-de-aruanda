package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.marketing.model.EmailConfig;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaEmailConfigRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailConfigEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EmailConfigService {

    private final JpaEmailConfigRepository emailConfigRepository;

    public EmailConfig getConfig() {
        return emailConfigRepository.findAll().stream()
                .findFirst()
                .map(this::toDomain)
                .orElse(null);
    }

    @Transactional
    public EmailConfig saveConfig(EmailConfig config) {
        EmailConfigEntity entity = toEntity(config);
        // Ensure we only have one config
        List<EmailConfigEntity> existing = emailConfigRepository.findAll();
        if (!existing.isEmpty()) {
            entity.setId(existing.get(0).getId());
        }
        return toDomain(emailConfigRepository.save(entity));
    }

    public EmailConfig toDomain(EmailConfigEntity entity) {
        if (entity == null) return null;
        return EmailConfig.builder()
                .id(entity.getId())
                .mailHost(entity.getMailHost())
                .mailPort(entity.getMailPort())
                .mailUsername(entity.getMailUsername())
                .mailPassword(entity.getMailPassword())
                .mailSenderAddress(entity.getMailSenderAddress())
                .mailSenderName(entity.getMailSenderName())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    public EmailConfigEntity toEntity(EmailConfig config) {
        if (config == null) return null;
        return EmailConfigEntity.builder()
                .id(config.getId())
                .mailHost(config.getMailHost())
                .mailPort(config.getMailPort())
                .mailUsername(config.getMailUsername())
                .mailPassword(config.getMailPassword())
                .mailSenderAddress(config.getMailSenderAddress())
                .mailSenderName(config.getMailSenderName())
                .updatedAt(config.getUpdatedAt())
                .build();
    }
}

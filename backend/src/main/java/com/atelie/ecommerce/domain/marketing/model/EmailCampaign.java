package com.atelie.ecommerce.domain.marketing.model;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailCampaign {
    private UUID id;
    private String name;
    private String subject;
    private String content;
    private CampaignStatus status;
    private Integer totalRecipients;
    private Integer sentCount;
    private String audience;
    private UUID signatureId;
    private LocalDateTime scheduledAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public enum CampaignStatus {
        PENDING, SENDING, PAUSED, COMPLETED, FAILED
    }
}

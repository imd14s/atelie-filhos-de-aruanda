package com.atelie.ecommerce.domain.marketing.model;

import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailTemplate {
    private UUID id;
    private String slug;
    private String name;
    private String subject;
    private String content;
    private UUID signatureId;
    private AutomationType automationType;
    private String automationDescription;
    private boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

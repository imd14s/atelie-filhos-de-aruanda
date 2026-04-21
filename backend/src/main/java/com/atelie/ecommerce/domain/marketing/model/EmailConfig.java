package com.atelie.ecommerce.domain.marketing.model;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailConfig {
    private UUID id;
    private String mailHost;
    private Integer mailPort;
    private String mailUsername;
    private String mailSenderAddress;
    private String mailSenderName;
    private LocalDateTime updatedAt;
}

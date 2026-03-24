package com.atelie.ecommerce.domain.marketing.model;

import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailConfig {
    private UUID id;
    private String mailHost;
    private Integer mailPort;
    private String mailUsername;
    private String mailPassword;
    private String mailSenderAddress;
    private String mailSenderName;
    private LocalDateTime updatedAt;
}

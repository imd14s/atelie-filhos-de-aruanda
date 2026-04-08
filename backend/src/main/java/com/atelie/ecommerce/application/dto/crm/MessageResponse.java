package com.atelie.ecommerce.application.dto.crm;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class MessageResponse {
    private String id;
    private String name;
    private String email;
    private String subject;
    private String message;
    private String reply;
    private LocalDateTime createdAt;
    private LocalDateTime repliedAt;
    private boolean replied;
}

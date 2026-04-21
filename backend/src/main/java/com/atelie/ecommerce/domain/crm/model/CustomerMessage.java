package com.atelie.ecommerce.domain.crm.model;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CustomerMessage {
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

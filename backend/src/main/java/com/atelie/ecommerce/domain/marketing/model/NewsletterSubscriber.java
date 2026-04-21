package com.atelie.ecommerce.domain.marketing.model;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NewsletterSubscriber {
    private UUID id;
    private String email;
    private Boolean emailVerified;
    private String verificationToken;
    private Boolean active;
    private LocalDateTime subscribedAt;
}

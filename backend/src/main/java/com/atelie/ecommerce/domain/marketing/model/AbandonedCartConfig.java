package com.atelie.ecommerce.domain.marketing.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AbandonedCartConfig {

    private UUID id;
    private Boolean enabled;
    @Builder.Default
    private List<Map<String, Object>> triggers = new java.util.ArrayList<>();
    private Map<String, Object> metadata;
    private LocalDateTime updatedAt;
}

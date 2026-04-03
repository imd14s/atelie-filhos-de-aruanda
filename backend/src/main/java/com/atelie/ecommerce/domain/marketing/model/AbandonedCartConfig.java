package com.atelie.ecommerce.domain.marketing.model;

import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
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
    private List<Map<String, Object>> triggers = new ArrayList<>();
    private Map<String, Object> metadata;
    private LocalDateTime updatedAt;
}

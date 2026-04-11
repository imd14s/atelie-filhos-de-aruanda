package com.atelie.ecommerce.domain.marketing.model;

import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AbandonedCartConfig {

    private UUID id;
    private Boolean enabled;
    @Builder.Default
    private List<CartTrigger> triggers = new ArrayList<>();
    private CartMetadata metadata;
    private LocalDateTime updatedAt;
}

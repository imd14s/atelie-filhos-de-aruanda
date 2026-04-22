package com.atelie.ecommerce.domain.catalog.model;


import java.time.LocalDateTime;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Category {
    private UUID categoryId;
    private String name;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static Category create(UUID id, String name, Boolean active) {
        return Category.builder()
                .categoryId(id)
                .name(name)
                .active(active)
                .build();
    }
}

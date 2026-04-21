package com.atelie.ecommerce.application.dto.admin;

import com.atelie.ecommerce.domain.service.model.ServiceType;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.Builder;
import lombok.Data;



@Data
@Builder
public class ServiceProviderResponse {
    private UUID id;
    private ServiceType serviceType;
    private String code;
    private String name;
    private boolean enabled;
    private int priority;
    private String driverKey;
    private boolean healthEnabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

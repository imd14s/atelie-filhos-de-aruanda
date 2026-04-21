package com.atelie.ecommerce.api.admin.mapper;
import com.atelie.ecommerce.application.dto.admin.StaffNotificationResponseDTO;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationConfig;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;






@Component
public class StaffNotificationMapper {

    public StaffNotificationResponseDTO toResponse(StaffNotificationConfig domain) {
        if (domain == null) return null;
        return new StaffNotificationResponseDTO(
            domain.getId(),
            domain.getUserId(),
            domain.getEventType() != null ? domain.getEventType().name() : null,
            domain.getEventType() != null ? domain.getEventType().getDescription() : null,
            domain.isEnabled()
        );
    }

    public List<StaffNotificationResponseDTO> toResponse(List<StaffNotificationConfig> domains) {
        if (domains == null) return List.of();
        return domains.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }
}

package com.atelie.ecommerce.api.admin;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.atelie.ecommerce.api.admin.mapper.StaffNotificationMapper;
import com.atelie.ecommerce.application.dto.admin.StaffNotificationConfigRequest;
import com.atelie.ecommerce.application.dto.admin.StaffNotificationResponseDTO;
import com.atelie.ecommerce.application.dto.admin.StaffUserResponse;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.application.service.user.UserService;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationConfig;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;



 
 
 
/**
 * Controller for managing staff-specific notifications and configurations.
 */
@RestController
@RequestMapping("/api/admin/staff-notifications")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminStaffNotificationController {
 
    private final StaffNotificationService staffNotificationService;
    private final UserService userService;
    private final StaffNotificationMapper notificationMapper;
 
    /**
     * Lists internal staff users (ADMIN or EMPLOYEE).
     */
    @GetMapping("/users")
    public ResponseEntity<List<StaffUserResponse>> listStaffUsers() {
        return ResponseEntity.ok(userService.findStaffUsers().stream()
                .map(u -> StaffUserResponse.builder()
                        .id(u.getId().toString())
                        .name(u.getName())
                        .email(u.getEmail())
                        .role(u.getRole() != null ? u.getRole().name() : null)
                        .build())
                .collect(Collectors.toList()));
    }
 
    /**
     * Retrieves specific notification configurations for a staff member.
     */
    @GetMapping("/{userId}")
    public ResponseEntity<List<StaffNotificationResponseDTO>> getUserConfigs(@PathVariable UUID userId) {
        return ResponseEntity.ok(notificationMapper.toResponse(staffNotificationService.getConfigsByUserId(userId)));
    }
 
    /**
     * Updates notification configurations for a specified staff member.
     */
    @PutMapping("/{userId}")
    public ResponseEntity<Void> updateConfigs(
            @PathVariable UUID userId, 
            @RequestBody List<@Valid StaffNotificationConfigRequest> configs) {
        
        List<StaffNotificationConfig> domainConfigs = configs.stream()
                .map(dto -> StaffNotificationConfig.builder()
                        .userId(userId)
                        .eventType(StaffNotificationType.valueOf(dto.getEventType()))
                        .enabled(dto.isEnabled())
                        .build())
                .collect(Collectors.toList());
        
        staffNotificationService.updateConfigs(userId, domainConfigs);
        return ResponseEntity.noContent().build();
    }
}

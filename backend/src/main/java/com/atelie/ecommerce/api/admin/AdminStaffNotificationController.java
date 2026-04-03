package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.api.admin.dto.StaffUserResponse;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationConfig;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.auth.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/staff-notifications")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminStaffNotificationController {

    private final StaffNotificationService staffNotificationService;
    private final UserRepository userRepository;

    /**
     * Lista usuários com permissões administrativas (ADMIN ou EMPLOYEE).
     * 
     * @return Lista de DTOs tipados.
     */
    @GetMapping("/users")
    public ResponseEntity<List<StaffUserResponse>> listStaffUsers() {
        List<User> users = userRepository.findAll();
        
        List<StaffUserResponse> response = users.stream()
                .filter(u -> u.getRole() != null && ("ADMIN".equals(u.getRole().name()) || "EMPLOYEE".equals(u.getRole().name())))
                .map(u -> StaffUserResponse.builder()
                        .id(u.getId().toString())
                        .name(u.getName())
                        .email(u.getEmail())
                        .role(u.getRole().name())
                        .build())
                .collect(Collectors.toList());
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{userId}")
    public ResponseEntity<List<StaffNotificationConfig>> getUserConfigs(@PathVariable String userId) {
        return ResponseEntity.ok(staffNotificationService.getConfigsByUserId(userId));
    }

    @PutMapping("/{userId}")
    public ResponseEntity<Void> updateConfigs(@PathVariable String userId, @RequestBody List<StaffNotificationConfig> configs) {
        staffNotificationService.updateConfigs(userId, configs);
        return ResponseEntity.noContent().build();
    }
}

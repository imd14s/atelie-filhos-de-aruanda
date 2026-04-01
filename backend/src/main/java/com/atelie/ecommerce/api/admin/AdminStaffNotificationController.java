package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationConfig;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.auth.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/staff-notifications")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminStaffNotificationController {

    private final StaffNotificationService staffNotificationService;
    private final UserRepository userRepository;

    @GetMapping("/users")
    public ResponseEntity<List<Map<String, Object>>> listStaffUsers() {
        List<User> users = userRepository.findAll();
        
        List<Map<String, Object>> response = users.stream()
                .filter(u -> u.getRole() != null && ("ADMIN".equals(u.getRole().name()) || "EMPLOYEE".equals(u.getRole().name())))
                .map(u -> {
                    Map<String, Object> map = new java.util.HashMap<>();
                    map.put("id", u.getId().toString());
                    map.put("name", u.getName());
                    map.put("email", u.getEmail());
                    map.put("role", u.getRole().name());
                    return map;
                })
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

package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.api.admin.dto.CreateUserDTO;
import com.atelie.ecommerce.api.admin.dto.AdminUserResponse;
import com.atelie.ecommerce.api.admin.dto.AdminUserUpdateRequest;
import com.atelie.ecommerce.application.service.auth.AuthService;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.auth.model.Role;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final AuthService authService;
    private final JpaUserRepository userRepository;

    public AdminUserController(AuthService authService, JpaUserRepository userRepository) {
        this.authService = authService;
        this.userRepository = userRepository;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> createEmployee(@Valid @RequestBody CreateUserDTO request) {
        authService.createEmployee(request);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AdminUserResponse>> listEmployees() {
        return ResponseEntity.ok(userRepository.findAll().stream()
                .map(AdminUserResponse::fromEntity)
                .collect(Collectors.toList()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AdminUserResponse> updateEmployee(@PathVariable UUID id, @RequestBody AdminUserUpdateRequest details) {
        return userRepository.findById(id)
                .map(user -> {
                    if (!user.getEmail().equalsIgnoreCase(details.getEmail()) && 
                        userRepository.existsByEmail(details.getEmail())) {
                        throw new com.atelie.ecommerce.api.common.exception.ConflictException("Este e-mail já está em uso por outro usuário.");
                    }
                    user.setName(details.getName());
                    user.setEmail(details.getEmail());
                    if (details.getRole() != null) {
                        user.setRole(details.getRole().toUpperCase());
                    }
                    user.setActive(details.getActive());
                    user.setBirthDate(details.getBirthDate());
                    user.setGender(details.getGender());
                    user.setCellphone(details.getCellphone());
                    return ResponseEntity.ok(AdminUserResponse.fromEntity(userRepository.save(user)));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteUser(@PathVariable UUID id) {
        if (userRepository.existsById(id)) {
            userRepository.deleteById(id);
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }
}

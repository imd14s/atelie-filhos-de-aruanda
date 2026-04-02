package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.api.admin.dto.AdminUserResponse;
import com.atelie.ecommerce.api.admin.dto.AdminUserUpdateRequest;
import com.atelie.ecommerce.api.admin.dto.CreateUserDTO;
import com.atelie.ecommerce.api.admin.mapper.AdminUserResponseMapper;
import com.atelie.ecommerce.application.service.admin.AdminUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Controller para gestão de usuários administrativa.
 * Segue princípios RESTful e Clean Architecture, delegando lógica para a camada de serviço.
 */
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService adminUserService;
    private final AdminUserResponseMapper userMapper;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AdminUserResponse> createEmployee(@Valid @RequestBody CreateUserDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(userMapper.toResponse(adminUserService.createEmployee(request)));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AdminUserResponse>> listEmployees() {
        return ResponseEntity.ok(adminUserService.listAll().stream()
                .map(userMapper::toResponse)
                .collect(Collectors.toList()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AdminUserResponse> updateEmployee(
            @PathVariable UUID id, 
            @Valid @RequestBody AdminUserUpdateRequest details) {
        return ResponseEntity.ok(userMapper.toResponse(adminUserService.update(id, details)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteUser(@PathVariable UUID id) {
        adminUserService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

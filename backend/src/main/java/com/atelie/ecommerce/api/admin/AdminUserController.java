package com.atelie.ecommerce.api.admin;
import com.atelie.ecommerce.api.admin.mapper.AdminUserResponseMapper;
import com.atelie.ecommerce.application.dto.admin.AdminUserResponse;
import com.atelie.ecommerce.application.dto.admin.AdminUserUpdateRequest;
import com.atelie.ecommerce.application.dto.admin.CreateUserDTO;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.admin.AdminUserService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;






/**
 * Controller para gestão de usuários administrativa.
 * Segue princípios RESTful e Clean Architecture, delegando lógica para a camada de serviço.
 */
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final AdminUserService adminUserService;
    private final AdminUserResponseMapper userMapper;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AdminUserResponse> createEmployee(@Valid @RequestBody CreateUserDTO request, @AuthenticationPrincipal UserPrincipal principal) {
        com.atelie.ecommerce.domain.admin.dto.CreateUserRequest domain = 
            new com.atelie.ecommerce.domain.admin.dto.CreateUserRequest(
                request.getName(),
                request.getEmail(),
                request.getPassword(),
                request.getRole(),
                request.getCellphone(),
                request.getBirthDate(),
                request.getGender()
            );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(userMapper.toResponse(adminUserService.createEmployee(domain, principal)));
    }

    @GetMapping
    public ResponseEntity<Page<AdminUserResponse>> listEmployees(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String search,
            Pageable pageable) {
        return ResponseEntity.ok(adminUserService.listByRole(role, search, pageable)
                .map(userMapper::toResponse));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AdminUserResponse> updateEmployee(
            @PathVariable UUID id, 
            @Valid @RequestBody AdminUserUpdateRequest details,
            @AuthenticationPrincipal UserPrincipal principal) {
        com.atelie.ecommerce.domain.admin.dto.AdminUserUpdateRequest domain = 
            new com.atelie.ecommerce.domain.admin.dto.AdminUserUpdateRequest(
                details.getName(),
                details.getEmail(),
                details.getRole(),
                details.getActive(),
                details.getBirthDate(),
                details.getGender(),
                details.getCellphone()
            );
        return ResponseEntity.ok(userMapper.toResponse(adminUserService.update(id, domain, principal)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteUser(@PathVariable UUID id, @AuthenticationPrincipal UserPrincipal principal) {
        adminUserService.delete(id, principal);
        return ResponseEntity.noContent().build();
    }
}

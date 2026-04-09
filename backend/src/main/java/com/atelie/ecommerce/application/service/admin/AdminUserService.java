package com.atelie.ecommerce.application.service.admin;

import com.atelie.ecommerce.domain.admin.dto.AdminUserUpdateRequest;
import com.atelie.ecommerce.domain.admin.dto.CreateUserRequest;
import com.atelie.ecommerce.domain.exception.ConflictException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.application.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdminUserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final com.atelie.ecommerce.application.service.audit.AuditService auditService;

    public Page<User> listAll(Pageable pageable) {
        return userRepository.findAll(pageable);
    }

    public Page<User> listByRole(String role, String search, Pageable pageable) {
        if (role != null && !role.isBlank()) {
            Role userRole = Role.valueOf(role.toUpperCase());
            if (search != null && !search.isBlank()) {
                return userRepository.findByRoleAndNameContainingIgnoreCase(userRole, search, pageable);
            }
            return userRepository.findByRole(userRole, pageable);
        }
        
        if (search != null && !search.isBlank()) {
            return userRepository.findByNameContainingIgnoreCase(search, pageable);
        }
        
        return userRepository.findAll(pageable);
    }

    @Transactional
    public User createEmployee(CreateUserRequest request, UserPrincipal principal) {
        userRepository.findByEmail(request.email()).ifPresent(user -> {
            throw new ConflictException("E-mail já cadastrado.");
        });

        Role role = request.role() != null ? Role.valueOf(request.role().toUpperCase()) : Role.EMPLOYEE;

        User newUser = User.builder()
                .name(request.name())
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .role(role)
                .emailVerified(true)
                .active(true)
                .birthDate(request.birthDate())
                .gender(request.gender())
                .cellphone(request.cellphone())
                .build();

        User saved = userRepository.save(newUser);
        auditService.log(
            com.atelie.ecommerce.domain.audit.model.AuditAction.CREATE,
            com.atelie.ecommerce.domain.audit.model.AuditResource.USER,
            saved.getEmail(),
            "Membro da equipe criado pelo administrador.",
            principal
        );
        return saved;
    }

    @Transactional
    public User update(UUID id, AdminUserUpdateRequest details, UserPrincipal principal) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

        if (!user.getEmail().equalsIgnoreCase(details.email()) && 
            userRepository.existsByEmail(details.email())) {
            throw new ConflictException("Este e-mail já está em uso por outro usuário.");
        }

        user.setName(details.name());
        user.setEmail(details.email());
        if (details.role() != null) {
            user.setRole(Role.valueOf(details.role().toUpperCase()));
        }
        user.setActive(details.active());
        user.setBirthDate(details.birthDate());
        user.setGender(details.gender());
        user.setCellphone(details.cellphone());

        User updated = userRepository.save(user);
        auditService.log(
            com.atelie.ecommerce.domain.audit.model.AuditAction.UPDATE,
            com.atelie.ecommerce.domain.audit.model.AuditResource.USER,
            updated.getEmail(),
            "Usuário atualizado pelo administrador.",
            principal
        );
        return updated;
    }

    @Transactional
    public void delete(UUID id, UserPrincipal principal) {
        if (!userRepository.existsById(id)) {
            throw new NotFoundException("Usuário não encontrado.");
        }
        userRepository.deleteById(id);
        auditService.log(
            com.atelie.ecommerce.domain.audit.model.AuditAction.DELETE,
            com.atelie.ecommerce.domain.audit.model.AuditResource.USER,
            id.toString(),
            "Usuário excluído pelo administrador.",
            principal
        );
    }
}

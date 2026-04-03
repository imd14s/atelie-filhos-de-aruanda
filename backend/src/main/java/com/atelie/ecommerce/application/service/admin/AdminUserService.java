package com.atelie.ecommerce.application.service.admin;

import com.atelie.ecommerce.api.admin.dto.AdminUserUpdateRequest;
import com.atelie.ecommerce.api.admin.dto.CreateUserDTO;
import com.atelie.ecommerce.api.common.exception.ConflictException;
import com.atelie.ecommerce.api.common.exception.NotFoundException;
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

    @Transactional
    public User createEmployee(CreateUserDTO request, UserPrincipal principal) {
        userRepository.findByEmail(request.getEmail()).ifPresent(user -> {
            throw new ConflictException("E-mail já cadastrado.");
        });

        Role role = request.getRole() != null ? Role.valueOf(request.getRole().toUpperCase()) : Role.EMPLOYEE;

        User newUser = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(role)
                .emailVerified(true)
                .active(true)
                .birthDate(request.getBirthDate())
                .gender(request.getGender())
                .cellphone(request.getCellphone())
                .build();

        User saved = userRepository.save(newUser);
        auditService.log(
            com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.CREATE,
            com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.USER,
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

        if (!user.getEmail().equalsIgnoreCase(details.getEmail()) && 
            userRepository.existsByEmail(details.getEmail())) {
            throw new ConflictException("Este e-mail já está em uso por outro usuário.");
        }

        user.setName(details.getName());
        user.setEmail(details.getEmail());
        if (details.getRole() != null) {
            user.setRole(Role.valueOf(details.getRole().toUpperCase()));
        }
        user.setActive(details.getActive());
        user.setBirthDate(details.getBirthDate());
        user.setGender(details.getGender());
        user.setCellphone(details.getCellphone());

        User updated = userRepository.save(user);
        auditService.log(
            com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.UPDATE,
            com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.USER,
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
            com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.DELETE,
            com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.USER,
            id.toString(),
            "Usuário excluído pelo administrador.",
            principal
        );
    }
}

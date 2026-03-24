package com.atelie.ecommerce.application.service.user;

import com.atelie.ecommerce.api.common.exception.BusinessException;
import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserPromotionService {

    private final JpaUserRepository userRepository;

    /**
     * Promove um usuário para um novo papel.
     * Regra: Apenas ADMIN pode promover. CUSTOMER nunca pode ser promovido para ADMIN ou EMPLOYEE.
     */
    @Transactional
    public UserEntity promoteUser(UUID adminId, UUID targetUserId, String newRole) {
        UserEntity admin = userRepository.findById(adminId)
                .orElseThrow(() -> new NotFoundException("Administrador não encontrado"));

        if (!"ADMIN".equals(admin.getRole())) {
            throw new BusinessException("Apenas administradores podem promover usuários");
        }

        UserEntity targetUser = userRepository.findById(targetUserId)
                .orElseThrow(() -> new NotFoundException("Usuário alvo não encontrado"));

        if ("CUSTOMER".equals(targetUser.getRole())) {
            throw new BusinessException("Usuários do tipo CUSTOMER não podem ser promovidos a ADMIN ou EMPLOYEE");
        }

        if (!"ADMIN".equals(newRole) && !"EMPLOYEE".equals(newRole)) {
            throw new BusinessException("Papel de destino inválido");
        }

        targetUser.setRole(newRole);
        return userRepository.save(targetUser);
    }

    /**
     * Verifica permissão de acesso ao Dashboard.
     * Regra: Apenas ADMIN e EMPLOYEE podem acessar.
     */
    public boolean canAccessDashboard(String role) {
        return "ADMIN".equals(role) || "EMPLOYEE".equals(role);
    }

    /**
     * Verifica permissão de acesso ao Frontend (Loja).
     * Regra: ADMIN e CUSTOMER podem acessar. EMPLOYEE não pode acessar o frontend.
     */
    public boolean canAccessFrontend(String role) {
        return "ADMIN".equals(role) || "CUSTOMER".equals(role);
    }
}

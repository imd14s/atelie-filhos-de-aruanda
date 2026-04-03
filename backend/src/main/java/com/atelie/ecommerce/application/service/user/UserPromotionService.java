package com.atelie.ecommerce.application.service.user;

import com.atelie.ecommerce.api.common.exception.BusinessException;
import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.auth.model.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserPromotionService {

    private final UserRepository userRepository;

    /**
     * Promove um usuário para um novo papel.
     * Regra: Apenas ADMIN pode promover. CUSTOMER nunca pode ser promovido para ADMIN ou EMPLOYEE.
     */
    @Transactional
    public User promoteUser(UUID adminId, UUID targetUserId, String newRoleStr) {
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new NotFoundException("Administrador não encontrado"));

        if (admin.getRole() != Role.ADMIN) {
            throw new BusinessException("Apenas administradores podem promover usuários");
        }

        User targetUser = userRepository.findById(targetUserId)
                .orElseThrow(() -> new NotFoundException("Usuário alvo não encontrado"));

        // Se o usuário alvo for CUSTOMER, não pode ser promovido a nada (conforme regra existente)
        if (targetUser.getRole() == Role.CUSTOMER) {
            throw new BusinessException("Usuários do tipo CUSTOMER não podem ser promovidos a ADMIN ou EMPLOYEE");
        }

        Role newRole;
        try {
            newRole = Role.valueOf(newRoleStr);
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Papel de destino inválido: " + newRoleStr);
        }

        if (newRole != Role.ADMIN && newRole != Role.EMPLOYEE) {
            throw new BusinessException("Papel de destino inválido para promoção");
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

package com.atelie.ecommerce.infrastructure.security.authorizer;

import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.infrastructure.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Componente responsável pela autorização de acesso a recursos de Pedidos.
 * Utilizado via SpEL em anotações @PreAuthorize nos Controllers.
 */
@Slf4j
@Component("orderAuthorizer")
@RequiredArgsConstructor
public class OrderAuthorizer {

    private final OrderRepository orderRepository;

    /**
     * Verifica se o usuário autenticado pode acessar ou manipular um pedido específico.
     * Regra: ADMIN tem acesso total. Usuário comum só acessa se for o dono do pedido.
     *
     * @param orderId ID do pedido (como String ou UUID)
     * @param authentication Contexto de autenticação do Spring Security
     * @return true se permitido, false caso contrário
     */
    public boolean canAccess(Object orderId, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        // 1. ADMIN tem passe livre
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        
        if (isAdmin) {
            return true;
        }

        // 2. Extrair User ID do Principal
        if (!(authentication.getPrincipal() instanceof UserPrincipal)) {
            return false;
        }
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        String currentUserId = principal.getId();

        // 3. Validar posse do pedido
        String idStr = String.valueOf(orderId);
        return orderRepository.findById(idStr)
                .map(Order::getUserId)
                .map(ownerId -> ownerId.equals(currentUserId))
                .orElse(false);
    }
}

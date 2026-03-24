package com.atelie.ecommerce.application.service.user;

import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.JpaCartRepository;
import com.atelie.ecommerce.infrastructure.persistence.customer.repository.JpaUserAddressRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductFavoriteRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductQuestionRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductSubscriptionRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductViewHistoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderRepository;
import com.atelie.ecommerce.infrastructure.persistence.review.JpaReviewRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserDeletionService {

    private final JpaUserRepository userRepository;
    private final JpaUserAddressRepository addressRepository;
    private final JpaProductFavoriteRepository favoriteRepository;
    private final JpaCartRepository cartRepository;
    private final JpaOrderRepository orderRepository;
    private final JpaReviewRepository reviewRepository;
    private final JpaProductQuestionRepository questionRepository;
    private final JpaProductSubscriptionRepository subscriptionRepository;
    private final JpaProductViewHistoryRepository viewHistoryRepository;
    private final com.atelie.ecommerce.infrastructure.service.media.MediaStorageService mediaStorageService;

    /**
     * Exclui um usuário e limpa seus dados relacionados.
     * 
     * @param userId ID do usuário a ser excluído
     */
    @Transactional
    public void deleteUser(UUID userId) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

        log.info("Iniciando processo de exclusão para o usuário: {} ({})", user.getName(), userId);

        // 1. Limpar endereços
        addressRepository.deleteAllByUserId(userId);
        log.debug("Endereços excluídos para o usuário {}", userId);

        // 2. Limpar favoritos
        favoriteRepository.deleteByUserId(userId);
        log.debug("Favoritos excluídos para o usuário {}", userId);

        // 3. Limpar carrinho
        cartRepository.deleteByUserId(userId);
        log.debug("Carrinho excluído para o usuário {}", userId);

        // 4. Limpar Histórico de Visualização
        viewHistoryRepository.deleteByUserId(userId);
        log.debug("Histórico de visualização excluído para o usuário {}", userId);

        // 5. Limpar Perguntas de Produtos (mandatório pois userId é non-nullable)
        questionRepository.deleteByUserId(userId);
        log.debug("Perguntas de produtos excluídas para o usuário {}", userId);

        // 6. Limpar Assinaturas de Produtos (mandatório pois userId é non-nullable)
        subscriptionRepository.deleteByUserId(userId);
        log.debug("Assinaturas de produtos excluídas para o usuário {}", userId);

        // 7. Limpar Avaliações
        reviewRepository.deleteByUserId(userId);
        log.debug("Avaliações excluídas para o usuário {}", userId);

        // 8. Anonimizar Pedidos (Garante integridade sem perder histórico de vendas)
        orderRepository.nullifyUserId(userId);
        log.debug("Pedidos anonimizados para o usuário {}", userId);

        // 9. Deletar Mídia Física (Avatar)
        if (user.getPhotoUrl() != null) {
            mediaStorageService.delete(user.getPhotoUrl());
        }

        // 10. Excluir o usuário
        userRepository.delete(user);
        log.info("Usuário {} excluído com sucesso do sistema.", userId);
    }
}

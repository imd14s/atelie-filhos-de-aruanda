package com.atelie.ecommerce.application.service.user;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.cart.gateway.CartGateway;
import com.atelie.ecommerce.domain.customer.gateway.AddressGateway;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.marketing.ProductViewHistoryGateway;
import com.atelie.ecommerce.domain.marketing.gateway.ProductFavoriteGateway;
import com.atelie.ecommerce.domain.marketing.gateway.ProductQuestionGateway;
import com.atelie.ecommerce.domain.marketing.gateway.ProductSubscriptionGateway;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.domain.order.gateway.OrderGateway;
import com.atelie.ecommerce.domain.review.gateway.ReviewGateway;

@Service
public class UserDeletionService {

	private static final Logger log = LoggerFactory.getLogger(UserDeletionService.class);

	private final UserRepository userRepository;
	private final AddressGateway addressGateway;
	private final ProductFavoriteGateway favoriteGateway;
	private final CartGateway cartGateway;
	private final OrderGateway orderGateway;
	private final ReviewGateway reviewGateway;
	private final ProductQuestionGateway questionGateway;
	private final ProductSubscriptionGateway subscriptionGateway;
	private final ProductViewHistoryGateway viewHistoryGateway;
	private final MediaGateway mediaGateway;

	public UserDeletionService(UserRepository userRepository, AddressGateway addressGateway,
			ProductFavoriteGateway favoriteGateway, CartGateway cartGateway, OrderGateway orderGateway,
			ReviewGateway reviewGateway, ProductQuestionGateway questionGateway,
			ProductSubscriptionGateway subscriptionGateway, ProductViewHistoryGateway viewHistoryGateway,
			MediaGateway mediaGateway) {
		this.userRepository = userRepository;
		this.addressGateway = addressGateway;
		this.favoriteGateway = favoriteGateway;
		this.cartGateway = cartGateway;
		this.orderGateway = orderGateway;
		this.reviewGateway = reviewGateway;
		this.questionGateway = questionGateway;
		this.subscriptionGateway = subscriptionGateway;
		this.viewHistoryGateway = viewHistoryGateway;
		this.mediaGateway = mediaGateway;
	}

	/**
	 * Exclui um usuário e limpa seus dados relacionados.
	 *
	 * @param userId
	 *            ID do usuário a ser excluído
	 */
	@Transactional
	public void deleteUser(UUID userId) {
		User user = userRepository.findById(userId).orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

		log.info("Iniciando processo de exclusão para o usuário: {} ({})", user.getName(), userId);

		// 1. Limpar endereços
		addressGateway.deleteByUserId(userId);
		log.debug("Endereços excluídos para o usuário {}", userId);

		// 2. Limpar favoritos
		favoriteGateway.deleteByUserId(userId);
		log.debug("Favoritos excluídos para o usuário {}", userId);

		// 3. Limpar carrinho
		cartGateway.deleteByUserId(userId);
		log.debug("Carrinho excluído para o usuário {}", userId);

		// 4. Limpar Histórico de Visualização
		viewHistoryGateway.deleteAllByUserId(userId);
		log.debug("Histórico de visualização excluído para o usuário {}", userId);

		// 5. Limpar Perguntas de Produtos (mandatório pois userId é non-nullable)
		questionGateway.deleteByUserId(userId);
		log.debug("Perguntas de produtos excluídas para o usuário {}", userId);

		// 6. Limpar Assinaturas de Produtos (mandatório pois userId é non-nullable)
		subscriptionGateway.deleteByUserId(userId);
		log.debug("Assinaturas de produtos excluídas para o usuário {}", userId);

		// 7. Limpar Avaliações
		reviewGateway.deleteByUserId(userId);
		log.debug("Avaliações excluídas para o usuário {}", userId);

		// 8. Anonimizar Pedidos (Garante integridade sem perder histórico de vendas)
		orderGateway.nullifyUserId(userId);
		log.debug("Pedidos anonimizados para o usuário {}", userId);

		// 9. Deletar Mídia Física (Avatar)
		if (user.getPhotoUrl() != null) {
			mediaGateway.delete(user.getPhotoUrl());
		}

		// 10. Excluir o usuário
		userRepository.delete(user);
		log.info("Usuário {} excluído com sucesso do sistema.", userId);
	}
}

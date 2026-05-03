package com.atelie.ecommerce.application.service.cart;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.cart.dto.CartSyncRequest;
import com.atelie.ecommerce.domain.cart.gateway.CartGateway;
import com.atelie.ecommerce.domain.cart.model.Cart;
import com.atelie.ecommerce.domain.cart.model.CartItem;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.gateway.ProductVariantGateway;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.exception.BusinessException;

/**
 * Serviço responsável pela gestão do carrinho de compras. Segue os princípios
 * de Clean Architecture, operando com modelos de Domínio e Gateways.
 */
@Service
public class CartService {

	private static final Logger log = LoggerFactory.getLogger(CartService.class);

	private final CartGateway cartGateway;
	private final ProductGateway productGateway;
	private final ProductVariantGateway variantGateway;
	private final UserRepository userRepository;

	public CartService(CartGateway cartGateway, ProductGateway productGateway, ProductVariantGateway variantGateway,
			UserRepository userRepository) {
		this.cartGateway = cartGateway;
		this.productGateway = productGateway;
		this.variantGateway = variantGateway;
		this.userRepository = userRepository;
	}

	/**
	 * Obtém o carrinho do usuário. Se não existir, cria um novo.
	 *
	 * @return Modelo de Domínio Cart
	 */
	@Transactional
	public Cart getCartByUserId(UUID userId) {
		log.info("Buscando carrinho para o usuário: {}", userId);
		return cartGateway.findByUserId(userId).orElseGet(() -> cartGateway.save(buildNewCart(userId)));
	}

	private static final int MAX_QUANTITY_PER_ITEM = 99;

	/**
	 * Sincroniza os itens do carrinho com a lista fornecida. Valida limites de
	 * quantidade: mínimo 1, máximo 99 por item.
	 *
	 * @return Modelo de Domínio Cart atualizado
	 */
	@Transactional
	public Cart syncCart(CartSyncRequest request) {
		int itemsCount = request.items() != null ? request.items().size() : 0;
		log.info("Sincronizando carrinho para usuário: {}. Itens recebidos: {}", request.userId(), itemsCount);

		Cart cart = cartGateway.findByUserId(request.userId()).orElseGet(() -> buildNewCart(request.userId()));

		if (request.items() == null) {
			cart.setItems(new ArrayList<>());
			cart.setUpdatedAt(LocalDateTime.now());
			return cartGateway.save(cart);
		}

		List<CartItem> domainItems = new ArrayList<>();
		boolean productNotFound = false;
		boolean variantNotFound = false;

		for (CartSyncRequest.CartItem itemDto : request.items()) {
			Integer quantityValue = itemDto.quantity();
			int quantity = (quantityValue != null) ? quantityValue : 1;

			if (quantity <= 0) {
				throw new BusinessException("Quantidade inválida: deve ser maior que zero");
			}
			if (quantity > MAX_QUANTITY_PER_ITEM) {
				throw new BusinessException("Quantidade máxima por item excedida (máximo 99)");
			}

			if (itemDto.id() == null) {
				continue;
			}

			Optional<Product> productOpt = productGateway.findById(itemDto.id());
			if (productOpt.isEmpty()) {
				productNotFound = true;
				continue;
			}
			Product product = productOpt.get();

			ProductVariant variant = null;
			if (itemDto.variantId() != null) {
				Optional<ProductVariant> variantOpt = variantGateway.findById(itemDto.variantId());
				if (variantOpt.isEmpty()) {
					variantNotFound = true;
					continue;
				}
				variant = variantOpt.get();
			}

			// Usar dados da variante (ou da variante principal se não especificada)
			ProductVariant mainVariant = variant != null ? variant
					: product.getVariants().stream().filter(ProductVariant::getIsMain).findFirst()
							.orElse(product.getVariants().get(0));

			domainItems.add(CartItem.builder().productId(product.getId()).variantId(mainVariant.getId())
					.productName(mainVariant.getTitle()).quantity(quantity).price(mainVariant.getPrice())
					.addedAt(LocalDateTime.now()).build());
		}

		if (domainItems.isEmpty() && !request.items().isEmpty() && (productNotFound || variantNotFound)) {
			if (variantNotFound) {
				throw new BusinessException("Variante não encontrada");
			}
			throw new BusinessException("Produto não encontrado");
		}

		cart.setItems(domainItems);
		cart.setUpdatedAt(LocalDateTime.now());

		return cartGateway.save(cart);
	}

	private Cart buildNewCart(UUID userId) {
		log.info("Iniciando criação de novo objeto de carrinho para usuário: {}", userId);
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new BusinessException("Usuário inexistente para criação de carrinho: " + userId));

		return Cart.builder().userId(user.getId()).createdAt(LocalDateTime.now()).updatedAt(LocalDateTime.now())
				.build();
	}

	/** Remove todos os itens do carrinho. */
	@Transactional
	public void clearCart(UUID userId) {
		log.info("Limpando carrinho do usuário: {}", userId);
		cartGateway.findByUserId(userId).ifPresent(cart -> {
			cart.getItems().clear();
			cart.setUpdatedAt(LocalDateTime.now());
			cartGateway.save(cart);
		});
	}
}

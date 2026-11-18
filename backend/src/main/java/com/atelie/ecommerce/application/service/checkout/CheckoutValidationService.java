package com.atelie.ecommerce.application.service.checkout;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.gateway.ProductVariantGateway;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;

@Service
@RequiredArgsConstructor
public class CheckoutValidationService {

	private static final Logger log = LoggerFactory.getLogger(CheckoutValidationService.class);

	private static final int MAX_QUANTITY_PER_ITEM = 99;
	private static final int MAX_ITEMS_IN_CART = 50;

	private static final java.util.regex.Pattern XSS_PATTERN = java.util.regex.Pattern
			.compile("<[^>]*>|script|javascript|onerror|onload|onclick", java.util.regex.Pattern.CASE_INSENSITIVE);

	private static final java.util.regex.Pattern SQL_INJECTION_PATTERN = java.util.regex.Pattern.compile(
			"\\b(SELECT|INSERT|UPDATE|DELETE|DROP|UNION|ALTER|CREATE|TRUNCATE)\\b|;|--|\\bxp_\\b|'\\s*or\\s*'",
			java.util.regex.Pattern.CASE_INSENSITIVE);

	private static final java.util.Set<String> VALID_PAYMENT_METHODS = java.util.Set.of("pix", "card", "credit_card",
			"debit_card", "boleto", "mercado_pago");

	private final InventoryService inventoryService;
	private final CouponService couponService;
	private final ProductGateway productGateway;
	private final ProductVariantGateway variantGateway;

	public void validateSafeInput(com.atelie.ecommerce.domain.checkout.dto.CheckoutProcessRequest request) {
		// 1. Validar campos básicos de identidade
		validateStringSafe("Nome do cliente", request.customerName(), true, true, true);
		validateStringSafe("Email do cliente", request.customerEmail(), true, true, true);
		validateStringSafe("Documento do cliente", request.customerDocument(), false, false, true);
		validateStringSafe("Telefone do cliente", request.customerPhone(), false, true, true);

		// 2. Validar endereço de frete (sanitização total)
		if (request.shipping() != null) {
			validateStringSafe("Rua", request.shipping().street(), false, true, true);
			validateStringSafe("Número", request.shipping().number(), false, true, true);
			validateStringSafe("Complemento", request.shipping().complement(), false, true, true);
			validateStringSafe("Bairro", request.shipping().neighborhood(), false, true, true);
			validateStringSafe("Cidade", request.shipping().city(), false, true, true);
			validateStringSafe("Estado", request.shipping().state(), false, true, true);
			validateStringSafe("CEP", request.shipping().zipCode(), false, true, true);

			if (request.shipping().price() != null && request.shipping().price().compareTo(BigDecimal.ZERO) < 0) {
				throw new IllegalArgumentException("Preço do frete não pode ser negativo");
			}
		}

		// 3. Validar cupons e UTMs
		validateStringSafe("Código do cupom", request.couponCode(), false, true, true);
		validateStringSafe("UTM Source", request.utmSource(), false, true, true);
		validateStringSafe("UTM Medium", request.utmMedium(), false, true, true);
		validateStringSafe("UTM Campaign", request.utmCampaign(), false, true, true);

		// 4. Validar preços e regras de negócio
		if (request.discount() != null && request.discount().compareTo(BigDecimal.ZERO) < 0) {
			throw new IllegalArgumentException("Desconto não pode ser negativo");
		}

		validatePaymentMethod(request.paymentMethod());

		if (request.items() == null || request.items().isEmpty()) {
			throw new IllegalArgumentException("O pedido deve conter itens");
		}
	}

	/**
	 * Valida se uma string é segura contra XSS e SQL Injection.
	 *
	 * @param fieldName
	 *            Nome do campo para a mensagem de erro
	 * @param value
	 *            Valor a ser validado
	 * @param required
	 *            Se o campo é obrigatório
	 * @param checkXss
	 *            Se deve checar XSS
	 * @param checkSql
	 *            Se deve checar SQLi
	 */
	private void validateStringSafe(String fieldName, String value, boolean required, boolean checkXss,
			boolean checkSql) {
		if (value == null || value.isBlank()) {
			if (required) {
				throw new IllegalArgumentException(fieldName + " é obrigatório");
			}
			return;
		}

		if (checkXss && XSS_PATTERN.matcher(value).find()) {
			log.warn("Tentativa de XSS detectada no campo: {}", fieldName);
			throw new IllegalArgumentException(fieldName + " contém caracteres inválidos (Security Alert)");
		}

		if (checkSql && SQL_INJECTION_PATTERN.matcher(value).find()) {
			log.warn("Tentativa de SQL Injection detectada no campo: {}", fieldName);
			throw new IllegalArgumentException(fieldName + " contém caracteres inválidos (Security Alert)");
		}
	}

	public void validatePaymentMethod(String paymentMethod) {
		if (paymentMethod == null || paymentMethod.isBlank()) {
			throw new IllegalArgumentException("Método de pagamento é obrigatório");
		}
		if (!VALID_PAYMENT_METHODS.contains(paymentMethod.toLowerCase())) {
			throw new IllegalArgumentException("Método de pagamento inválido: " + paymentMethod);
		}
	}

	public void validateStock(
			List<com.atelie.ecommerce.domain.checkout.dto.CheckoutProcessRequest.CheckoutItem> items) {
		for (var item : items) {
			if (item.quantity() > MAX_QUANTITY_PER_ITEM) {
				throw new IllegalArgumentException("Quantidade máxima por item é " + MAX_QUANTITY_PER_ITEM);
			}
			if (item.variantId() != null) {
				int stock = inventoryService.getStock(item.variantId());
				if (stock < item.quantity()) {
					throw new IllegalArgumentException("Estoque insuficiente para o produto");
				}
			} else if (item.productId() != null) {
				productGateway.findById(item.productId()).ifPresent(product -> {
					if (Boolean.FALSE.equals(product.getActive())) {
						throw new IllegalArgumentException("Produto indisponível");
					}
				});
			}
		}
	}

	public void validateCartLimits(
			List<com.atelie.ecommerce.domain.checkout.dto.CheckoutProcessRequest.CheckoutItem> items) {
		if (items.size() > MAX_ITEMS_IN_CART) {
			throw new IllegalArgumentException("Número máximo de itens no carrinho é " + MAX_ITEMS_IN_CART);
		}
		for (var item : items) {
			if (item.quantity() < 1) {
				throw new IllegalArgumentException("Quantidade mínima é 1");
			}
			if (item.quantity() > MAX_QUANTITY_PER_ITEM) {
				throw new IllegalArgumentException("Quantidade máxima por item é " + MAX_QUANTITY_PER_ITEM);
			}
		}
	}

    /**
     * Validates a coupon code via CouponService, including the total discount cap.
     * The paymentMethod determines whether the 30% combined cap (coupon + PIX)
     * or the 25% coupon-only cap applies.
     *
     * @param couponCode    the coupon code
     * @param userId        the user attempting to use the coupon
     * @param cartTotal     the product subtotal (before shipping)
     * @param cartProductIds product IDs in the cart (for product-restricted coupons)
     * @param paymentMethod the payment method ("pix", "card", etc.) — null treated as non-PIX
     * @return validation result with discount amount or rejection message
     */
    public CouponValidationResult validateCoupon(String couponCode, UUID userId, BigDecimal cartTotal,
            List<String> cartProductIds, String paymentMethod) {
        return validateCoupon(couponCode, userId, null, cartTotal, cartProductIds, paymentMethod);
    }

    /**
     * Canonical coupon validation with the checkout e-mail as identity
     * fallback for guest checkouts: the e-mail enforces the per-user usage
     * limit when there is no account.
     *
     * @param couponCode    the coupon code
     * @param userId        the account attempting to use the coupon (null for guest)
     * @param customerEmail checkout e-mail (nullable)
     * @param cartTotal     the product subtotal (before shipping)
     * @param cartProductIds product IDs in the cart (for product-restricted coupons)
     * @param paymentMethod the payment method ("pix", "card", etc.) — null treated as non-PIX
     * @return validation result with discount amount or rejection message
     */
    public CouponValidationResult validateCoupon(String couponCode, UUID userId, String customerEmail,
            BigDecimal cartTotal, List<String> cartProductIds, String paymentMethod) {
        if (couponCode == null || couponCode.isBlank()) {
            return CouponValidationResult.invalid("Código de cupom é obrigatório");
        }
        // Only route to the e-mail-aware overload when a checkout e-mail is present.
        // Without it (logged users), the legacy 5-arg path keeps the exact old behavior.
        if (customerEmail == null || customerEmail.isBlank()) {
            return couponService.validate(couponCode, userId, cartTotal, cartProductIds, paymentMethod);
        }
        return couponService.validate(couponCode, userId, customerEmail, cartTotal, cartProductIds, paymentMethod);
    }

    /**
     * Backward-compatible overload — assumes non-PIX payment method.
     */
    public CouponValidationResult validateCoupon(String couponCode, UUID userId, BigDecimal cartTotal,
            List<String> cartProductIds) {
        return validateCoupon(couponCode, userId, null, cartTotal, cartProductIds, null);
    }

    /**
     * Overload with the guest checkout e-mail, assuming non-PIX payment method.
     */
    public CouponValidationResult validateCoupon(String couponCode, UUID userId, String customerEmail,
            BigDecimal cartTotal, List<String> cartProductIds) {
        return validateCoupon(couponCode, userId, customerEmail, cartTotal, cartProductIds, null);
    }

	/**
	 * Calculates the real cart subtotal by looking up variant prices from the database.
	 * Uses the server-side prices (Zero Trust) instead of client-provided values.
	 * @param items Cart items with productId, variantId and quantity
	 * @return The real subtotal sum of (variant.price * quantity) for all items
	 */
	public BigDecimal calculateCartSubtotal(
			List<com.atelie.ecommerce.domain.checkout.dto.CheckoutProcessRequest.CheckoutItem> items) {
		BigDecimal subtotal = BigDecimal.ZERO;
		for (var item : items) {
			if (item.variantId() != null) {
				var variant = variantGateway.findById(item.variantId());
				if (variant.isPresent()) {
					BigDecimal price = variant.get().getPrice() != null ? variant.get().getPrice() : BigDecimal.ZERO;
					subtotal = subtotal.add(price.multiply(BigDecimal.valueOf(item.quantity())));
				}
			} else if (item.productId() != null) {
				var product = productGateway.findById(item.productId());
				if (product.isPresent() && product.get().getVariants() != null && !product.get().getVariants().isEmpty()) {
					BigDecimal price = product.get().getVariants().get(0).getPrice() != null
							? product.get().getVariants().get(0).getPrice() : BigDecimal.ZERO;
					subtotal = subtotal.add(price.multiply(BigDecimal.valueOf(item.quantity())));
				}
			}
		}
		return subtotal;
	}

	public void validateProductsExistAndActive(
			List<com.atelie.ecommerce.domain.checkout.dto.CheckoutProcessRequest.CheckoutItem> items) {
		for (var item : items) {
			if (item.variantId() != null) {
				variantGateway.findById(item.variantId()).ifPresentOrElse(variant -> {
					if (Boolean.FALSE.equals(variant.getActive())) {
						throw new IllegalArgumentException("Variante indisponível");
					}
				}, () -> {
					throw new IllegalArgumentException("Variante não encontrada");
				});
			} else if (item.productId() != null) {
				productGateway.findById(item.productId()).ifPresentOrElse(product -> {
					if (Boolean.FALSE.equals(product.getActive())) {
						throw new IllegalArgumentException("Produto indisponível");
					}
				}, () -> {
					throw new IllegalArgumentException("Produto não encontrado");
				});
			}
		}
	}
}

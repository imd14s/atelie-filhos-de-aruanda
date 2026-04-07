package com.atelie.ecommerce.application.service.checkout;

import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.gateway.ProductVariantGateway;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CheckoutValidationService {

    private static final int MAX_QUANTITY_PER_ITEM = 99;
    private static final int MAX_ITEMS_IN_CART = 50;

    private static final Set<String> VALID_PAYMENT_METHODS = Set.of(
        "pix", "credit_card", "debit_card", "boleto", "mercado_pago"
    );

    private final InventoryService inventoryService;
    private final CouponService couponService;
    private final ProductGateway productGateway;
    private final ProductVariantGateway variantGateway;

    public void validatePaymentMethod(String paymentMethod) {
        if (paymentMethod == null || paymentMethod.isBlank()) {
            throw new IllegalArgumentException("Método de pagamento é obrigatório");
        }
        if (!VALID_PAYMENT_METHODS.contains(paymentMethod.toLowerCase())) {
            throw new IllegalArgumentException("Método de pagamento inválido: " + paymentMethod);
        }
    }

    public void validateStock(List<com.atelie.ecommerce.domain.checkout.dto.CheckoutProcessRequest.CheckoutItem> items) {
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
                        throw new IllegalArgumentException("Produto indisponível: " + product.getName());
                    }
                });
            }
        }
    }

    public void validateCartLimits(List<com.atelie.ecommerce.domain.checkout.dto.CheckoutProcessRequest.CheckoutItem> items) {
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

    public CouponValidationResult validateCoupon(String couponCode, UUID userId, BigDecimal cartTotal, List<String> cartProductIds) {
        if (couponCode == null || couponCode.isBlank()) {
            return CouponValidationResult.invalid("Código de cupom é obrigatório");
        }
        return couponService.validate(couponCode, userId, cartTotal, cartProductIds);
    }

    public void validateProductsExistAndActive(List<com.atelie.ecommerce.domain.checkout.dto.CheckoutProcessRequest.CheckoutItem> items) {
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
                        throw new IllegalArgumentException("Produto indisponível: " + product.getName());
                    }
                }, () -> {
                    throw new IllegalArgumentException("Produto não encontrado");
                });
            }
        }
    }
}

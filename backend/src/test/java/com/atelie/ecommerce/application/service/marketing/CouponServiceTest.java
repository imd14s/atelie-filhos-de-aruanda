package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.repository.CouponRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Stream;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CouponServiceTest {

    @Mock
    private CouponRepository couponRepository;

    @Mock
    private JpaProductVariantRepository variantRepository;

    @InjectMocks
    private CouponService couponService;

    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID COUPON_ID = UUID.randomUUID();
    private static final String CODE = "OFF10";

    @Test
    @DisplayName("create - Sucesso")
    void create_Success() {
        Coupon coupon = new Coupon();
        coupon.setCode(CODE);
        when(couponRepository.findByCode(CODE)).thenReturn(Optional.empty());
        when(couponRepository.save(coupon)).thenReturn(coupon);

        Coupon result = couponService.create(coupon);

        assertNotNull(result);
        verify(couponRepository).save(coupon);
    }

    @Test
    @DisplayName("create - Código Duplicado")
    void create_DuplicateCode_ThrowsException() {
        Coupon coupon = new Coupon();
        coupon.setCode(CODE);
        when(couponRepository.findByCode(CODE)).thenReturn(Optional.of(coupon));

        assertThrows(IllegalArgumentException.class, () -> couponService.create(coupon));
    }

    record ValidateTestCase(
            String description,
            LocalDateTime endDate,
            Integer usageLimit,
            Integer usedCount,
            BigDecimal minPurchase,
            UUID ownerId,
            List<UUID> validProductIds,
            BigDecimal cartTotal,
            List<String> cartProductIds,
            UUID currentUserId,
            boolean expectedValid,
            String expectedMessage
    ) {}

    @ParameterizedTest(name = "{0}")
    @MethodSource("validateScenarios")
    void validate_Ddt(ValidateTestCase testCase) {
        Coupon coupon = new Coupon();
        coupon.setCode(CODE);
        coupon.setEndDate(testCase.endDate);
        coupon.setUsageLimit(testCase.usageLimit);
        coupon.setUsedCount(testCase.usedCount != null ? testCase.usedCount : 0);
        coupon.setMinPurchaseValue(testCase.minPurchase);
        coupon.setOwnerId(testCase.ownerId);
        coupon.setValidProductIds(testCase.validProductIds);

        when(couponRepository.findByCode(CODE)).thenReturn(Optional.of(coupon));

        if (testCase.cartProductIds != null) {
            for (String idStr : testCase.cartProductIds) {
                try {
                    UUID variantId = UUID.fromString(idStr);
                    ProductVariantEntity variant = mock(ProductVariantEntity.class);
                    ProductEntity product = new ProductEntity();
                    product.setId(variantId);
                    lenient().when(variant.getProduct()).thenReturn(product);
                    lenient().when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
                } catch (Exception ignored) {}
            }
        }

        CouponValidationResult result = couponService.validate(CODE, testCase.currentUserId, testCase.cartTotal, testCase.cartProductIds);
 
        assertEquals(testCase.expectedValid, result.valid(), testCase.description);
        if (!testCase.expectedValid) {
            assertEquals(testCase.expectedMessage, result.message());
        }
    }

    static Stream<Arguments> validateScenarios() {
        UUID otherUser = UUID.randomUUID();
        UUID prodA = UUID.randomUUID();
        UUID prodB = UUID.randomUUID();

        return Stream.of(
                Arguments.of(new ValidateTestCase("Válido - Sem restrições", null, null, null, null, null, null, BigDecimal.valueOf(100), null, USER_ID, true, null)),
                Arguments.of(new ValidateTestCase("Erro - Expirado", LocalDateTime.now().minusDays(1), null, null, null, null, null, BigDecimal.valueOf(100), null, USER_ID, false, "Este cupom expirou.")),
                Arguments.of(new ValidateTestCase("Erro - Limite de uso", null, 5, 5, null, null, null, BigDecimal.valueOf(100), null, USER_ID, false, "Este cupom atingiu o limite de uso.")),
                Arguments.of(new ValidateTestCase("Erro - Valor mínimo", null, null, null, BigDecimal.valueOf(200), null, null, BigDecimal.valueOf(100), null, USER_ID, false, "Valor mínimo para este cupom: R$ 200")),
                Arguments.of(new ValidateTestCase("Erro - Dono diferente", null, null, null, null, otherUser, null, BigDecimal.valueOf(100), null, USER_ID, false, "Este cupom não está disponível para você.")),
                Arguments.of(new ValidateTestCase("Erro - Produtos específicos (carrinho vazio)", null, null, null, null, null, List.of(prodA), BigDecimal.valueOf(100), null, USER_ID, false, "Este cupom é válido apenas para produtos específicos.")),
                Arguments.of(new ValidateTestCase("Erro - Produto não permitido (inclui ID inválido)", null, null, null, null, null, List.of(prodA), BigDecimal.valueOf(100), List.of(prodB.toString(), "invalid-uuid"), USER_ID, false, "Este cupom não é válido para os produtos no seu carrinho.")),
                Arguments.of(new ValidateTestCase("Sucesso - Produto permitido", null, null, null, null, null, List.of(prodA), BigDecimal.valueOf(100), List.of(prodA.toString()), USER_ID, true, null))
        );
    }

    @Test
    @DisplayName("validate - Cupom Inexistente")
    void validate_CouponNotFound_ThrowsException() {
        when(couponRepository.findByCode(CODE)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> couponService.validate(CODE, USER_ID, BigDecimal.ONE, null));
    }

    @Test
    @DisplayName("update - Sucesso")
    void update_Success() {
        Coupon existing = new Coupon();
        Coupon details = new Coupon();
        details.setCode("NEWCODE");
        
        when(couponRepository.findById(COUPON_ID)).thenReturn(Optional.of(existing));
        when(couponRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Coupon result = couponService.update(COUPON_ID, details);

        assertEquals("NEWCODE", result.getCode());
        verify(couponRepository).save(any());
    }

    @Test
    @DisplayName("update - Não Encontrado")
    void update_NotFound_ThrowsException() {
        when(couponRepository.findById(COUPON_ID)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> couponService.update(COUPON_ID, new Coupon()));
    }

    @Test
    @DisplayName("delete - Sucesso")
    void delete_Success() {
        when(couponRepository.existsById(COUPON_ID)).thenReturn(true);
        couponService.delete(COUPON_ID);
        verify(couponRepository).deleteById(COUPON_ID);
    }

    @Test
    @DisplayName("validate - Variante resolve para Produto Válido")
    void validate_VariantResolvesToValidProduct() {
        UUID variantId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        
        Coupon coupon = new Coupon();
        coupon.setValidProductIds(List.of(productId));
        when(couponRepository.findByCode(CODE)).thenReturn(Optional.of(coupon));
        
        ProductVariantEntity variant = mock(ProductVariantEntity.class);
        ProductEntity product = new ProductEntity();
        product.setId(productId);
        when(variant.getProduct()).thenReturn(product);
        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));

        CouponValidationResult result = couponService.validate(CODE, USER_ID, BigDecimal.valueOf(100), List.of(variantId.toString()));
        assertTrue(result.valid());
    }

    @Test
    @DisplayName("validate - Variante sem Produto")
    void validate_VariantWithNoProduct() {
        UUID variantId = UUID.randomUUID();
        when(couponRepository.findByCode(CODE)).thenReturn(Optional.of(new Coupon() {{
            setValidProductIds(List.of(UUID.randomUUID()));
        }}));
        
        ProductVariantEntity variant = mock(ProductVariantEntity.class);
        when(variant.getProduct()).thenReturn(null);
        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));

        CouponValidationResult result = couponService.validate(CODE, USER_ID, BigDecimal.valueOf(100), List.of(variantId.toString()));
        assertFalse(result.valid());
    }

    @Test
    @DisplayName("getMyCoupons")
    void getMyCoupons_Success() {
        when(couponRepository.findMyCoupons(USER_ID)).thenReturn(List.of(new Coupon()));
        List<Coupon> result = couponService.getMyCoupons(USER_ID);
        assertFalse(result.isEmpty());
    }

    @Test
    @DisplayName("increment/decrementUsage - Casos Nulos")
    void usageOperations_Nulls() {
        Coupon coupon = new Coupon();
        coupon.setUsedCount(null); // Aqui!
        when(couponRepository.findByCode(CODE)).thenReturn(Optional.of(coupon));

        couponService.incrementUsage(CODE);
        assertEquals(1, coupon.getUsedCount());

        coupon.setUsedCount(null);
        couponService.decrementUsage(CODE); // usedCount == null -> no change
        assertNull(coupon.getUsedCount());
    }

    @Test
    @DisplayName("decrementUsage - Sucesso")
    void decrementUsage_Success() {
        Coupon coupon = new Coupon();
        coupon.setUsedCount(5);
        when(couponRepository.findByCode(CODE)).thenReturn(Optional.of(coupon));

        couponService.decrementUsage(CODE);

        assertEquals(4, coupon.getUsedCount());
        verify(couponRepository).save(coupon);
    }

    @Test
    @DisplayName("decrementUsage - Limite Zero")
    void decrementUsage_Zero_NoChange() {
        Coupon coupon = new Coupon();
        coupon.setUsedCount(0);
        when(couponRepository.findByCode(CODE)).thenReturn(Optional.of(coupon));

        couponService.decrementUsage(CODE);
        assertEquals(0, coupon.getUsedCount());
        verify(couponRepository, never()).save(any());
    }

    @Test
    @DisplayName("createCoupon - Casos não nulos")
    void createCoupon_WithValues() {
        Coupon coupon = new Coupon();
        coupon.setUsedCount(10);
        coupon.setActive(false);
        when(couponRepository.save(coupon)).thenReturn(coupon);

        Coupon result = couponService.createCoupon(coupon);

        assertEquals(10, result.getUsedCount());
        assertFalse(result.getActive());
    }
}

package com.atelie.ecommerce.application.service.marketing;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductFavoriteRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

/**
 * Testes do link de produto gerado nos e-mails de queda de preço.
 */
@ExtendWith(MockitoExtension.class)
class PriceDropNotificationServiceTest {

    private static final String FRONTEND_URL = "https://loja.com";

    @Mock
    private JpaProductFavoriteRepository favoriteRepository;

    @Mock
    private EmailCampaignService campaignService;

    @Mock
    private EmailTemplateService templateService;

    @Mock
    private DynamicConfigService configService;

    @InjectMocks
    private PriceDropNotificationService service;

    @Test
    @DisplayName("PD-N01: link do e-mail usa o slug da variante principal")
    void notifyPriceDrop_ShouldUseVariantSlugInEmailLink() {
        ProductVariantEntity variant = buildVariant("vela-oxala-oxala-unico", "100.00", "70.00");
        mockDependencies();

        service.notifyPriceDrop(buildProduct(variant));

        assertTrue(captureContent().contains(FRONTEND_URL + "/produto/vela-oxala-oxala-unico"));
    }

    @Test
    @DisplayName("PD-N02: sem slug o link do e-mail usa o catálogo /produtos")
    void notifyPriceDrop_ShouldFallbackToCatalogWhenVariantHasNoSlug() {
        ProductVariantEntity variant = buildVariant("   ", "100.00", "70.00");
        mockDependencies();

        service.notifyPriceDrop(buildProduct(variant));

        assertTrue(captureContent().contains(FRONTEND_URL + "/produtos"));
    }

    /**
     * Configura template e URL da loja usados pela notificação.
     */
    private void mockDependencies() {
        EmailTemplate template = EmailTemplate.builder()
                .subject("Baixou: {{product_name}}")
                .content("<a href=\"{{product_link}}\">Ver produto</a>")
                .build();
        when(templateService.getByAutomationType(AutomationType.PRODUCT_PRICE_DROP)).thenReturn(template);
        when(configService.requireString("app.frontend-url")).thenReturn(FRONTEND_URL);
    }

    /**
     * Captura o HTML enviado na campanha automática.
     *
     * @return conteúdo final com os placeholders já substituídos
     */
    private String captureContent() {
        ArgumentCaptor<String> contentCaptor = ArgumentCaptor.forClass(String.class);
        verify(campaignService).sendManualMessage(anyString(), contentCaptor.capture(), anyString());
        return contentCaptor.getValue();
    }

    /**
     * Monta um produto com a variante informada como principal.
     *
     * @param variant variante principal do produto
     * @return produto pronto para a notificação
     */
    private ProductEntity buildProduct(ProductVariantEntity variant) {
        return ProductEntity.builder()
                .id(UUID.randomUUID())
                .parentVariantId(variant.getId())
                .variants(List.of(variant))
                .build();
    }

    /**
     * Monta uma variante com preço anterior maior que o atual.
     *
     * @param slug          slug público da variante
     * @param oldPrice      preço usado como base da queda
     * @param currentPrice  preço atual da variante
     * @return variante principal do produto
     */
    private ProductVariantEntity buildVariant(String slug, String oldPrice, String currentPrice) {
        ProductVariantEntity variant = new ProductVariantEntity(null, "SKU-1", "Vela", "Descricao",
                new BigDecimal(currentPrice), 10, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE,
                true, true);
        variant.setSlug(slug);
        variant.setLastNotifiedPrice(new BigDecimal(oldPrice));
        return variant;
    }
}

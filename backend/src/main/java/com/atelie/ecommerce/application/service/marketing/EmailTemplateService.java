package com.atelie.ecommerce.application.service.marketing;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.domain.marketing.gateway.EmailTemplateGateway;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailSignature;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;

@Service
@RequiredArgsConstructor
public class EmailTemplateService {

    private final EmailTemplateGateway templateGateway;
    private final com.atelie.ecommerce.domain.media.MediaCleanupRegistrar mediaCleanupRegistrar;
    private final DynamicConfigService configService;
    private final EmailSignatureService signatureService;

    public List<EmailTemplate> getAllTemplates() {
        return templateGateway.findAll();
    }

    public Page<EmailTemplate> getAllTemplates(Pageable pageable) {
        return templateGateway.findAll(pageable);
    }

    public EmailTemplate getTemplateById(UUID templateId) {
        return templateGateway.findById(templateId)
                .orElseThrow(() -> new NoSuchElementException("Template não encontrado."));
    }

    public EmailTemplate getByAutomationType(AutomationType type) {
        return templateGateway.findByAutomationTypeAndActiveIsTrue(type).orElse(null);
    }

    @Transactional
    public EmailTemplate saveTemplate(EmailTemplate template) {
        return templateGateway.save(template);
    }

    @Transactional
    public EmailTemplate updateTemplate(UUID templateId, EmailTemplate partialUpdate) {
        EmailTemplate existing = getTemplateById(templateId);

        if (partialUpdate.getName() != null) {
            existing.setName(partialUpdate.getName());
        }
        if (partialUpdate.getSubject() != null) {
            existing.setSubject(partialUpdate.getSubject());
        }
        if (partialUpdate.getContent() != null) {
            existing.setContent(partialUpdate.getContent());
        }
        if (partialUpdate.getAutomationType() != null) {
            existing.setAutomationType(partialUpdate.getAutomationType());
        }
        existing.setSignatureId(partialUpdate.getSignatureId());
        existing.setAutomationDescription(partialUpdate.getAutomationDescription());
        existing.setActive(partialUpdate.isActive());

        return templateGateway.save(existing);
    }

    @Transactional
    public void deleteTemplate(UUID templateId) {
        EmailTemplate template = templateGateway.findById(templateId).orElse(null);
        java.util.Set<String> mediaUrls = template == null
                ? java.util.Collections.emptySet()
                : com.atelie.ecommerce.domain.media.RichTextMediaCollector.collect(template.getContent());

        templateGateway.deleteById(templateId);

        mediaCleanupRegistrar.scheduleCleanup(mediaUrls);
    }

    /**
     * Renders a template with brand card applied for preview purposes.
     * Replaces placeholders with sample values for visual preview.
     *
     * @param templateId the template UUID
     * @param context optional map of placeholder values to substitute
     * @return complete HTML document with brand card layout
     */
    public String renderPreview(UUID templateId, Map<String, String> context) {
        EmailTemplate template = getTemplateById(templateId);
        String content = template.getContent();

        Map<String, String> sampleContext = context != null ? context : getSampleContext(template.getAutomationType());
        for (Map.Entry<String, String> entry : sampleContext.entrySet()) {
            content = content.replace("{{{" + entry.getKey() + "}}}", entry.getValue());
            content = content.replace("{{" + entry.getKey() + "}}}", entry.getValue());
        }

		String frontendUrl = configService.get("app.frontend-url", "https://ateliefilhosdearuanda.com.br");
		String logoUrl = frontendUrl + "/logo.png";
		String unsubscribeLink = frontendUrl + "/unsubscribe";

		String signatureHtml = "";
		if (template.getSignatureId() != null) {
			try {
				EmailSignature signature = signatureService.findById(template.getSignatureId());
				if (signature != null) {
					signatureHtml = signatureService.generateHtml(signature);
					if (signature.getLogoUrl() != null && !signature.getLogoUrl().isBlank()) {
						logoUrl = signature.getLogoUrl();
					}
				}
			} catch (Exception exception) {
				// signature not found, continue without it
			}
		}

		return EmailTemplateRenderer.renderLayout(content, logoUrl, frontendUrl, unsubscribeLink, signatureHtml);
    }

    private Map<String, String> getSampleContext(AutomationType type) {
        return switch (type) {
            case USER_VERIFY -> Map.of("name", "João Silva", "code", "123456");
            case ORDER_CONFIRM, ORDER_PAYMENT_CONFIRMED, ORDER_OUT_FOR_DELIVERY, ORDER_SHIPPED,
                 ORDER_DELIVERED, ORDER_CANCELLED -> Map.of(
                    "customer_name", "Maria Santos",
                    "order_id", "1234",
                    "product_name", "Quadro Sagrada Fam\u00edlia",
                    "total_amount", "R$ 189,90",
                    "tracking_url", "https://rastreio.com/1234"
                );
            case PASSWORD_RESET, AFFILIATE_INVITE -> Map.of(
                    "name", "João Silva",
                    "reset_link", "https://atelie.com.br/reset/abc123"
                );
            case PASSWORD_CHANGE -> Map.of("name", "João Silva");
            case NEWSLETTER_CONFIRM -> Map.of("name", "João Silva");
            case PAYMENT_REJECTED -> Map.of(
                    "customer_name", "Maria Santos",
                    "order_id", "1234",
                    "status_message", "Cartão recusado",
                    "checkout_link", "https://atelie.com.br/checkout"
                );
            case CRM_REPLY -> Map.of(
                    "customer_name", "Maria Santos",
                    "subject", "Dúvida sobre produto",
                    "customer_message", "Gostaria de saber mais sobre o quadro...",
                    "reply_content", "Olá Maria, ficamos felizes em ajudar..."
                );
            case BLOG_COMMENT_REPLY -> Map.of(
                    "user_name", "Maria Santos",
                    "article_title", "Guia de Decoração Espiritual",
                    "comment_content", "Artigo maravilhoso!",
                    "reply_content", "Obrigada pelo carinho!"
                );
            case PRODUCT_PRICE_DROP -> Map.of(
                    "customer_name", "Maria Santos",
                    "product_name", "Quadro Sagrada Fam\u00edlia",
                    "new_price", "R$ 149,90",
                    "discount_percentage", "20",
                    "product_link", "https://atelie.com.br/produto/123"
                );
            case STAFF_ORDER_PLACED -> Map.of(
                    "order_id", "1234",
                    "customer_name", "Maria Santos",
                    "total_amount", "R$ 189,90"
                );
            case STAFF_ORDER_CANCELLED -> Map.of(
                    "order_id", "1234",
                    "customer_name", "Maria Santos",
                    "reason", "Cliente solicitou cancelamento"
                );
            case STAFF_BLOG_COMMENT -> Map.of(
                    "article_title", "Guia de Decoração",
                    "author_name", "Maria Santos",
                    "comment_content", "Artigo incrível!"
                );
            case STAFF_PRODUCT_REVIEW -> Map.of(
                    "product_name", "Quadro Sagrada Fam\u00edlia",
                    "customer_name", "Maria Santos",
                    "rating", "5",
                    "comment_content", "Adorei o produto!"
                );
            case ADMIN_NEW_CONTACT -> Map.of(
                    "name", "Maria Santos",
                    "email", "maria@email.com",
                    "subject", "Dúvida sobre entrega",
                    "message", "Gostaria de saber o prazo de entrega..."
                );
            default -> Map.of("name", "João Silva");
        };
    }
}

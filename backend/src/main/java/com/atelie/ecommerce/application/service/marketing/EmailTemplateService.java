package com.atelie.ecommerce.application.service.marketing;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.service.company.BrandIdentity;
import com.atelie.ecommerce.application.service.company.BrandIdentityService;
import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.domain.auth.gateway.UserGateway;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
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
    private final ProductGateway productGateway;
    private final UserGateway userGateway;
    private BrandIdentityService brandIdentityService;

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
        existing.setPreheader(partialUpdate.getPreheader());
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
     * Substitutes any placeholders provided via context map.
     * No mock data is injected — placeholders with no provided value remain as-is.
     *
     * @param templateId the template UUID
     * @param context optional map of placeholder values to substitute
     * @return complete HTML document with brand card layout
     */
    public String renderPreview(UUID templateId, Map<String, String> context) {
        EmailTemplate template = getTemplateById(templateId);
        String content = template.getContent();

        if (context != null) {
            for (Map.Entry<String, String> entry : context.entrySet()) {
                content = content.replace("{{{" + entry.getKey() + "}}}", entry.getValue());
                content = content.replace("{{" + entry.getKey() + "}}}", entry.getValue());
            }
        }

        BrandIdentity brand = brand();
        String frontendUrl = configService.get("app.frontend-url",
                brand.siteOr(EmailSampleScenarioCatalog.DEFAULT_FRONTEND_URL));
        String logoUrl = brand.logoUrl() != null ? brand.logoUrl() : frontendUrl + "/logo.png";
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

        return EmailTemplateRenderer.renderLayout(content, logoUrl, frontendUrl, unsubscribeLink, signatureHtml,
                null, brand);
    }

    /**
     * Returns the default body HTML for a given automation type with
     * {{{placeholder}}} tokens intact (no mock substitution).
     * Called from the frontend when the user clicks "CRIAR NOVO"
     * so the editor starts with the correct branded template.
     */
    public String getDefaultContentForType(AutomationType type) {
        return EmailTemplateRenderer.renderBody(type,
                Map.of(EmailTemplateRenderer.STORE_NAME_KEY, brand().storeName()));
    }

    /**
     * Renders a draft template (not yet persisted) wrapped in the brand layout.
     * Placeholder tokens are preserved as-is — no mock substitution is performed.
     *
     * @param automationType the AutomationType code
     * @param content        raw HTML with {{{placeholder}}} tokens
     * @param signatureId    optional signature id; when provided, the brand logo and signature
     *                       block are both resolved from the signature record
     */
    public String renderDraft(String automationType, String content, UUID signatureId) {
        BrandIdentity brand = brand();
        String frontendUrl = configService.get("app.frontend-url",
                brand.siteOr(EmailSampleScenarioCatalog.DEFAULT_FRONTEND_URL));
        String logoUrl = brand.logoUrl() != null ? brand.logoUrl() : frontendUrl + "/logo.png";
        String unsubscribeLink = frontendUrl + "/unsubscribe";
        String signatureHtml = "";

        if (signatureId != null) {
            try {
                EmailSignature signature = signatureService.findById(signatureId);
                if (signature != null) {
                    signatureHtml = signatureService.generateHtml(signature);
                    if (signature.getLogoUrl() != null && !signature.getLogoUrl().isBlank()) {
                        logoUrl = signature.getLogoUrl();
                    }
                }
            } catch (Exception exception) {
                // signature not found, fall back to default logo
            }
        }

        return EmailTemplateRenderer.renderLayout(content, logoUrl, frontendUrl, unsubscribeLink, signatureHtml,
                null, brand);
    }

    /**
     * Recebe a identidade da loja (cadastro da empresa). Opcional: sem ela, usa os
     * valores padrão.
     *
     * @param brandIdentityService identidade da loja
     */
    @Autowired(required = false)
    public void setBrandIdentityService(BrandIdentityService brandIdentityService) {
        this.brandIdentityService = brandIdentityService;
    }

    /**
     * Identidade atual da loja.
     *
     * @return identidade (padrão quando o serviço não está disponível)
     */
    private BrandIdentity brand() {
        return BrandIdentityService.currentOrDefault(brandIdentityService);
    }
}

package com.atelie.ecommerce.application.service.marketing;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.service.company.BrandIdentity;
import com.atelie.ecommerce.application.service.company.BrandIdentityService;
import com.atelie.ecommerce.domain.marketing.gateway.EmailSignatureGateway;
import com.atelie.ecommerce.domain.marketing.model.EmailSignature;
import com.atelie.ecommerce.domain.media.MediaCleanupRegistrar;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaEmailCampaignRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaEmailQueueRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaEmailTemplateRepository;

@Service
@RequiredArgsConstructor
public class EmailSignatureService {

    private final EmailSignatureGateway signatureGateway;
    private final MediaCleanupRegistrar mediaCleanupRegistrar;
    private final JpaEmailTemplateRepository templateRepository;
    private final JpaEmailCampaignRepository campaignRepository;
    private final JpaEmailQueueRepository queueRepository;
    private BrandIdentityService brandIdentityService;

    @Transactional
    public EmailSignature saveSignature(EmailSignature signature) {
        return signatureGateway.save(signature);
    }

    public List<EmailSignature> findAll() {
        return signatureGateway.findAll();
    }

    public Page<EmailSignature> findAll(Pageable pageable) {
        return signatureGateway.findAll(pageable);
    }

    public EmailSignature findById(UUID signatureId) {
        return signatureGateway.findById(signatureId)
                .orElseThrow(() -> new IllegalArgumentException("Assinatura não encontrada"));
    }

    @Transactional
    public void delete(UUID signatureId) {
        EmailSignature signature = signatureGateway.findById(signatureId)
                .orElseThrow(() -> new IllegalArgumentException("Assinatura não encontrada"));

        Set<String> mediaUrls = new HashSet<>();
        if (signature.getLogoUrl() != null && !signature.getLogoUrl().isBlank()) {
            mediaUrls.add(signature.getLogoUrl());
        }

        templateRepository.clearSignatureId(signatureId);
        campaignRepository.clearSignatureId(signatureId);
        queueRepository.clearSignatureId(signatureId);

        signatureGateway.deleteById(signatureId);

        mediaCleanupRegistrar.scheduleCleanup(mediaUrls);
    }

    public String generateHtml(EmailSignature sigData) {
        if (sigData == null)
            return "";

        BrandIdentity brand = brand();
        String logoUrl = firstFilled(sigData.getLogoUrl(), brand.logoUrl());
        String storeName = firstFilled(sigData.getStoreName(), brand.storeName());
        String ownerName = sigData.getOwnerName() != null ? sigData.getOwnerName() : "";
        String role = sigData.getRole() != null ? sigData.getRole() : "";
        String whatsapp = firstFilled(sigData.getWhatsapp(), brand.whatsapp());
        String email = firstFilled(sigData.getEmail(), brand.supportEmail());
        String storeUrl = firstFilled(sigData.getStoreUrl(), brand.siteUrl());
        String motto = sigData.getMotto() != null ? sigData.getMotto() : "";

        String displayUrl = storeUrl.replace("https://", "").replace("http://", "").replace("www.", "");

        return String.format(
                "<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"font-family: Arial, Helvetica, sans-serif; color: #0f2A44;\">\n"
                        + " <tr>\n"
                        + "  <td width=\"130\" valign=\"center\" style=\"padding-right: 20px; border-right: 2px solid #C9A24D;\">\n"
                        + "   <img src=\"%s\" alt=\"Logo %s\" width=\"110\" style=\"display: block; border-radius: 50%%; border: 1px solid #EBEBEB;\">\n"
                        + "  </td>\n"
                        + "  <td valign=\"center\" style=\"padding-left: 20px;\">\n"
                        + "   <h2 style=\"margin: 0 0 4px 0; color: #0f2A44; font-size: 20px; font-weight: bold; letter-spacing: 0.5px;\">%s</h2>\n"
                        + "   <p style=\"margin: 0 0 12px 0; color: #555555; font-size: 14px;\">\n"
                        + "    %s | <strong style=\"color: #0f2A44;\">%s</strong>\n"
                        + "   </p>\n"
                        + "   <p style=\"margin: 0; font-size: 13px; line-height: 1.6; color: #333333;\">\n"
                        + "    <span style=\"color: #C9A24D;\">\u2726</span> <strong>WhatsApp:</strong> %s<br>\n"
                        + "    <span style=\"color: #C9A24D;\">\u2726</span> <strong>E-mail:</strong> <a href=\"mailto:%s\" style=\"color: #0f2A44; text-decoration: none;\">%s</a><br>\n"
                        + "    <span style=\"color: #C9A24D;\">\u2726</span> <strong>Loja:</strong> <a href=\"%s\" style=\"color: #C9A24D; text-decoration: none; font-weight: bold;\">%s</a>\n"
                        + "   </p>\n"
                        + "  </td>\n"
                        + " </tr>\n"
                        + " <tr>\n"
                        + "  <td colspan=\"2\" style=\"padding-top: 15px;\">\n"
                        + "   <p style=\"margin: 0; font-size: 12px; color: #777777; font-style: italic; border-top: 1px solid #EEEEEE; padding-top: 8px;\">\n"
                        + "    %s\n"
                        + "   </p>\n"
                        + "  </td>\n"
                        + " </tr>\n"
                        + "</table>",
                escape(logoUrl), escape(storeName), escape(ownerName), escape(role), escape(storeName),
                escape(whatsapp), escape(email), escape(email), escape(storeUrl), escape(displayUrl), escape(motto));
    }

    /**
     * Valor da assinatura ou, quando vazio, o do cadastro da empresa.
     *
     * @param signatureValue valor da assinatura
     * @param companyValue   valor da empresa
     * @return valor resultante (nunca nulo)
     */
    private static String firstFilled(String signatureValue, String companyValue) {
        if (signatureValue != null && !signatureValue.isBlank()) {
            return signatureValue;
        }
        return companyValue != null ? companyValue : "";
    }

    /**
     * Escapes a signature field for safe insertion into the HTML template.
     *
     * @param value raw field value
     * @return HTML-escaped value
     */
    private static String escape(String value) {
        return EmailTemplateRenderer.escapeHtml(value);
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

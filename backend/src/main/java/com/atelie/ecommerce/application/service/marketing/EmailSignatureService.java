package com.atelie.ecommerce.application.service.marketing;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.marketing.gateway.EmailSignatureGateway;
import com.atelie.ecommerce.domain.marketing.model.EmailSignature;

@Service
@RequiredArgsConstructor
public class EmailSignatureService {

    private final EmailSignatureGateway signatureGateway;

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

    public EmailSignature findById(UUID id) {
        return signatureGateway.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Assinatura não encontrada"));
    }

    @Transactional
    public void delete(UUID id) {
        signatureGateway.deleteById(id);
    }

    public String generateHtml(EmailSignature sig) {
        if (sig == null)
            return "";

        String logoUrl = sig.getLogoUrl() != null ? sig.getLogoUrl() : "";
        String storeName = sig.getStoreName() != null ? sig.getStoreName() : "Ateliê Filhos de Aruanda";
        String ownerName = sig.getOwnerName() != null ? sig.getOwnerName() : "";
        String role = sig.getRole() != null ? sig.getRole() : "";
        String whatsapp = sig.getWhatsapp() != null ? sig.getWhatsapp() : "";
        String email = sig.getEmail() != null ? sig.getEmail() : "";
        String storeUrl = sig.getStoreUrl() != null ? sig.getStoreUrl() : "";
        String motto = sig.getMotto() != null ? sig.getMotto() : "";

        String displayUrl = storeUrl.replace("https://", "").replace("http://", "").replace("www.", "");

        return String.format(
                "<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"font-family: Arial, Helvetica, sans-serif; color: #1B2B42;\">\n"
                        +
                        "  <tr>\n" +
                        "    <td width=\"130\" valign=\"center\" style=\"padding-right: 20px; border-right: 2px solid #D4AF37;\">\n"
                        +
                        "      <img src=\"%s\" alt=\"Logo %s\" width=\"110\" style=\"display: block; border-radius: 50%%; border: 1px solid #EBEBEB;\">\n"
                        +
                        "    </td>\n" +
                        "    <td valign=\"center\" style=\"padding-left: 20px;\">\n" +
                        "      <h2 style=\"margin: 0 0 4px 0; color: #1B2B42; font-size: 20px; font-weight: bold; letter-spacing: 0.5px;\">%s</h2>\n"
                        +
                        "      <p style=\"margin: 0 0 12px 0; color: #555555; font-size: 14px;\">\n" +
                        "        %s | <strong style=\"color: #1B2B42;\">%s</strong>\n" +
                        "      </p>\n" +
                        "      <p style=\"margin: 0; font-size: 13px; line-height: 1.6; color: #333333;\">\n" +
                        "        <span style=\"color: #D4AF37;\">✦</span> <strong>WhatsApp:</strong> %s<br>\n" +
                        "        <span style=\"color: #D4AF37;\">✦</span> <strong>E-mail:</strong> <a href=\"mailto:%s\" style=\"color: #1B2B42; text-decoration: none;\">%s</a><br>\n"
                        +
                        "        <span style=\"color: #D4AF37;\">✦</span> <strong>Loja:</strong> <a href=\"%s\" style=\"color: #D4AF37; text-decoration: none; font-weight: bold;\">%s</a>\n"
                        +
                        "      </p>\n" +
                        "    </td>\n" +
                        "  </tr>\n" +
                        "  <tr>\n" +
                        "    <td colspan=\"2\" style=\"padding-top: 15px;\">\n" +
                        "        <p style=\"margin: 0; font-size: 12px; color: #777777; font-style: italic; border-top: 1px solid #EEEEEE; padding-top: 8px;\">\n"
                        +
                        "            %s\n" +
                        "        </p>\n" +
                        "    </td>\n" +
                        "  </tr>\n" +
                        "</table>",
                logoUrl, storeName, ownerName,
                role, storeName, whatsapp,
                email, email, storeUrl,
                displayUrl, motto);
    }
}

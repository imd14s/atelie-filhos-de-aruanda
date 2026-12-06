package com.atelie.ecommerce.application.service.marketing;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.atelie.ecommerce.application.service.company.BrandIdentity;
import com.atelie.ecommerce.application.service.company.BrandIdentityService;
import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.core.util.UnsubscribeTokenUtil;
import com.atelie.ecommerce.domain.marketing.model.EmailSignature;

/**
 * Single path that turns a template (subject + body) into the final e-mail.
 * <p>
 * Used both by the real delivery ({@link EmailService#sendEmail}) and by the admin
 * preview, so what the admin sees is exactly what the customer receives.
 */
@Service
public class EmailRenderPipeline {

    private static final Logger log = LoggerFactory.getLogger(EmailRenderPipeline.class);
    private static final String UNSUBSCRIBE_SECRET_KEY = "app.email.unsubscribe-secret";
    private static final int PREHEADER_MAX_LENGTH = 120;
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\{\\{\\{?\\s*([a-zA-Z0-9_]+)\\s*\\}?\\}\\}");

    private final DynamicConfigService configService;
    private final EmailSignatureService signatureService;
    private BrandIdentityService brandIdentityService;

    /**
     * @param configService    dynamic configuration (frontend URL, unsubscribe secret)
     * @param signatureService signature lookup and HTML generation
     */
    public EmailRenderPipeline(final DynamicConfigService configService,
            final EmailSignatureService signatureService) {
        this.configService = configService;
        this.signatureService = signatureService;
    }

    /**
     * Substitutes placeholders (same rules as {@link CommunicationService}) and renders the final e-mail.
     *
     * @param subjectTemplate subject with placeholders (not escaped — plain text)
     * @param contentTemplate body HTML with placeholders (values escaped, except trusted HTML keys)
     * @param context         placeholder values (may be null)
     * @param signatureId     optional signature id
     * @param recipient       recipient address (used in the unsubscribe link)
     * @return final rendered e-mail
     */
    public RenderedEmail render(final String subjectTemplate, final String contentTemplate,
            final Map<String, Object> context, final UUID signatureId, final String recipient) {
        String subject = substituteSubject(subjectTemplate, context);
        String body = substituteBody(contentTemplate, context);
        return renderFinal(subject, body, signatureId, recipient);
    }

    /**
     * Wraps an already-substituted body in the brand layout, exactly as it is delivered.
     *
     * @param subject     final subject
     * @param bodyContent final body HTML
     * @param signatureId optional signature id (logo + signature block)
     * @param recipient   recipient address (used in the unsubscribe link)
     * @return final rendered e-mail
     */
    public RenderedEmail renderFinal(final String subject, final String bodyContent,
            final UUID signatureId, final String recipient) {
        String frontendUrl = configService.requireString("app.frontend-url");
        String safeBody = bodyContent != null ? bodyContent : "";

        String signatureHtml = "";
        String signatureLogoUrl = null;
        if (signatureId != null) {
            try {
                EmailSignature signature = signatureService.findById(signatureId);
                if (signature != null) {
                    signatureHtml = signatureService.generateHtml(signature);
                    signatureLogoUrl = signature.getLogoUrl();
                }
            } catch (Exception exception) {
                log.warn("Could not load signature {}: {}", signatureId, exception.getMessage());
            }
        }

        BrandIdentity brand = brand();
        String logoUrl = signatureLogoUrl != null && !signatureLogoUrl.isBlank()
                ? signatureLogoUrl
                : brand.logoUrl() != null ? brand.logoUrl() : frontendUrl + "/logo.png";
        String unsubscribeLink = buildUnsubscribeLink(frontendUrl, recipient);
        String preheader = extractPreheader(safeBody);

        String html = EmailTemplateRenderer.renderLayout(
                safeBody, logoUrl, frontendUrl, unsubscribeLink, signatureHtml, preheader, brand);

        String safeSubject = subject != null ? subject : "";
        return new RenderedEmail(safeSubject, html, preheader, unsubscribeLink,
                findUnfilledPlaceholders(safeSubject, safeBody),
                html.getBytes(StandardCharsets.UTF_8).length);
    }

    /**
     * Builds the tokenized unsubscribe link, falling back to the plain page when no secret is set.
     *
     * @param frontendUrl store base URL
     * @param recipient   recipient address
     * @return unsubscribe URL
     */
    private String buildUnsubscribeLink(final String frontendUrl, final String recipient) {
        String safeRecipient = recipient != null ? recipient : "";
        String unsubscribeSecret = configService.getString(UNSUBSCRIBE_SECRET_KEY);
        String unsubscribeToken = UnsubscribeTokenUtil.generateToken(safeRecipient, unsubscribeSecret);
        if (unsubscribeToken == null || unsubscribeToken.isEmpty()) {
            log.warn("Unsubscribe secret not configured ({}). Using basic unsubscribe URL without token.",
                    UNSUBSCRIBE_SECRET_KEY);
            return frontendUrl + "/unsubscribe";
        }
        return frontendUrl + "/unsubscribe?token=" + unsubscribeToken
                + "&email=" + URLEncoder.encode(safeRecipient, StandardCharsets.UTF_8);
    }

    /**
     * Replaces {{{key}}} and {{key}} in the subject with raw values (plain text, no escaping).
     *
     * @param subjectTemplate subject with placeholders (may be null)
     * @param context         placeholder values (may be null)
     * @return substituted subject, empty string when null
     */
    public static String substituteSubject(final String subjectTemplate, final Map<String, Object> context) {
        String subject = subjectTemplate != null ? subjectTemplate : "";
        if (context == null) {
            return subject;
        }
        for (Map.Entry<String, Object> entry : context.entrySet()) {
            String value = entry.getValue() != null ? entry.getValue().toString() : "";
            subject = subject.replace("{{{" + entry.getKey() + "}}}", value);
            subject = subject.replace("{{" + entry.getKey() + "}}", value);
        }
        return subject;
    }

    /**
     * Replaces {{{key}}} and {{key}} in the body with HTML-escaped values
     * (see {@link CommunicationService#toBodyValue(String, Object)}).
     *
     * @param contentTemplate body HTML with placeholders (may be null)
     * @param context         placeholder values (may be null)
     * @return substituted body, empty string when null
     */
    public static String substituteBody(final String contentTemplate, final Map<String, Object> context) {
        String content = contentTemplate != null ? contentTemplate : "";
        if (context == null) {
            return content;
        }
        for (Map.Entry<String, Object> entry : context.entrySet()) {
            String value = CommunicationService.toBodyValue(entry.getKey(), entry.getValue());
            content = content.replace("{{{" + entry.getKey() + "}}}", value);
            content = content.replace("{{" + entry.getKey() + "}}", value);
        }
        return content;
    }

    /**
     * Lists placeholder names ({{{key}}} or {{key}}) still present in the given texts.
     *
     * @param texts texts to scan (null entries ignored)
     * @return distinct names in order of appearance
     */
    public static List<String> findUnfilledPlaceholders(final String... texts) {
        Set<String> names = new LinkedHashSet<>();
        for (String text : texts) {
            if (text == null) {
                continue;
            }
            Matcher matcher = PLACEHOLDER_PATTERN.matcher(text);
            while (matcher.find()) {
                names.add(matcher.group(1));
            }
        }
        return List.copyOf(names);
    }

    /**
     * Extracts a preview text from HTML body content for use as e-mail preheader.
     * Strips HTML tags and entities, normalizes whitespace and truncates to 120 characters.
     *
     * @param htmlContent raw HTML content (may be null)
     * @return clean plain-text preview, or empty string
     */
    public static String extractPreheader(final String htmlContent) {
        if (htmlContent == null || htmlContent.isBlank()) {
            return "";
        }
        String text = htmlContent
                .replaceAll("<[^>]*>", " ")
                .replaceAll("&[a-zA-Z]+;", " ")
                .replaceAll("\\s+", " ")
                .trim();
        if (text.isEmpty()) {
            return "";
        }
        return text.length() <= PREHEADER_MAX_LENGTH
                ? text
                : text.substring(0, PREHEADER_MAX_LENGTH) + "…";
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

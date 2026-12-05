package com.atelie.ecommerce.application.service.marketing;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import com.atelie.ecommerce.application.service.audit.ErrorLogService;
import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.core.util.PiiMaskingUtil;
import com.atelie.ecommerce.core.util.UnsubscribeTokenUtil;
import com.atelie.ecommerce.domain.marketing.model.EmailConfig;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final String UNSUBSCRIBE_SECRET_KEY = "app.email.unsubscribe-secret";
    private static final int PREHEADER_MAX_LENGTH = 120;

    private final DynamicConfigService configService;
    private final EmailSignatureService signatureService;
    private final EmailConfigService emailConfigService;
    private final ErrorLogService errorLogService;

    public EmailService(DynamicConfigService configService, EmailSignatureService signatureService,
            EmailConfigService emailConfigService, ErrorLogService errorLogService) {
        this.configService = configService;
        this.signatureService = signatureService;
        this.emailConfigService = emailConfigService;
        this.errorLogService = errorLogService;
    }

    private JavaMailSender createDynamicMailSender() {
        EmailConfig config = emailConfigService.getConfig();
        if (config == null) {
            throw new IllegalStateException("SMTP Configuration not found in database.");
        }

        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();

        mailSender.setHost(config.getMailHost());
        mailSender.setPort(config.getMailPort());

        mailSender.setUsername(configService.get("spring.mail.username", ""));
        mailSender.setPassword(configService.get("spring.mail.password", ""));

        Properties props = mailSender.getJavaMailProperties();
        props.put("mail.transport.protocol", "smtp");
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.debug", "false");

        return mailSender;
    }

    public void sendEmail(EmailQueue email) throws MessagingException {
        JavaMailSender mailSender = createDynamicMailSender();
        EmailConfig emailSettings = emailConfigService.getConfig();

        log.info("Sending email to {} - Subject: {}", PiiMaskingUtil.maskEmail(email.getRecipient()), email.getSubject());

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        String senderEmail = emailSettings.getMailSenderAddress();
        String senderName = emailSettings.getMailSenderName();
        String frontendUrl = configService.requireString("app.frontend-url");

        try {
            helper.setFrom(senderEmail, senderName);
        } catch (UnsupportedEncodingException exception) {
            helper.setFrom(senderEmail);
        }

        helper.setTo(email.getRecipient());
        helper.setSubject(email.getSubject());

        String bodyContent = email.getContent();
        String signatureHtml = "";
        String signatureLogoUrl = null;
        if (email.getSignatureId() != null) {
            try {
                var signature = signatureService.findById(email.getSignatureId());
                if (signature != null) {
                    signatureHtml = signatureService.generateHtml(signature);
                    signatureLogoUrl = signature.getLogoUrl();
                }
            } catch (Exception exception) {
            log.warn("Could not load signature {}: {}", email.getSignatureId(), exception.getMessage());
            }
        }

        String logoUrl = (signatureLogoUrl != null && !signatureLogoUrl.isBlank())
                ? signatureLogoUrl
                : frontendUrl + "/logo.png";

        // Generate tokenized unsubscribe URL
        String unsubscribeSecret = configService.getString(UNSUBSCRIBE_SECRET_KEY);
        String unsubscribeToken = UnsubscribeTokenUtil.generateToken(email.getRecipient(), unsubscribeSecret);
        String unsubscribeLink;
        if (!unsubscribeToken.isEmpty()) {
            unsubscribeLink = frontendUrl + "/unsubscribe?token=" + unsubscribeToken
                    + "&email=" + URLEncoder.encode(email.getRecipient(), StandardCharsets.UTF_8);
        } else {
            log.warn("Unsubscribe secret not configured ({}). Using basic unsubscribe URL without token.",
                    UNSUBSCRIBE_SECRET_KEY);
            unsubscribeLink = frontendUrl + "/unsubscribe";
        }

        // Extract preheader text from body content
        String preheaderText = extractPreheader(bodyContent);

        String cardHtml = EmailTemplateRenderer.renderLayout(
                bodyContent, logoUrl, frontendUrl, unsubscribeLink, signatureHtml, preheaderText);

        helper.setText(cardHtml, true);

        message.addHeader("List-Unsubscribe", "<" + unsubscribeLink + ">");
        message.addHeader("List-Unsubscribe-Post", "List-Unsubscribe=One-Click");

        try {
            mailSender.send(message);
        } catch (Exception exception) {
            errorLogService.logSystemError(exception, null, null);
            throw exception;
        }
    }

    /**
     * Extracts a preview text from HTML body content for use as email preheader.
     * Strips HTML tags, normalizes whitespace, and truncates to PREHEADER_MAX_LENGTH.
     *
     * @param htmlContent raw HTML content (may be null)
     * @return clean plain-text preview, or empty string
     */
    private static String extractPreheader(final String htmlContent) {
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
                : text.substring(0, PREHEADER_MAX_LENGTH) + "\u2026";
    }
}

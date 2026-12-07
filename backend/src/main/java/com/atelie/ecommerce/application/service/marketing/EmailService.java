package com.atelie.ecommerce.application.service.marketing;

import java.io.UnsupportedEncodingException;
import java.util.Properties;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import com.atelie.ecommerce.application.service.audit.ErrorLogService;
import com.atelie.ecommerce.application.service.company.BrandIdentity;
import com.atelie.ecommerce.application.service.company.BrandIdentityService;
import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.core.util.PiiMaskingUtil;
import com.atelie.ecommerce.domain.marketing.model.EmailConfig;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final DynamicConfigService configService;
    private final EmailRenderPipeline renderPipeline;
    private BrandIdentityService brandIdentityService;
    private final EmailConfigService emailConfigService;
    private final ErrorLogService errorLogService;
    private final String overrideHost;
    private final int overridePort;

    /**
     * @param configService      dynamic configuration (SMTP credentials)
     * @param renderPipeline     shared e-mail rendering path (also used by the admin preview)
     * @param emailConfigService SMTP host/port and sender from the database
     * @param errorLogService    error logging
     * @param overrideHost       optional SMTP host override ({@code app.mail.override.host}); set only
     *                           in the dev profile so local e-mails go to Mailpit
     * @param overridePort       SMTP port used together with {@code overrideHost}
     */
    public EmailService(DynamicConfigService configService, EmailRenderPipeline renderPipeline,
            EmailConfigService emailConfigService, ErrorLogService errorLogService,
            @Value("${app.mail.override.host:}") String overrideHost,
            @Value("${app.mail.override.port:0}") int overridePort) {
        this.configService = configService;
        this.renderPipeline = renderPipeline;
        this.emailConfigService = emailConfigService;
        this.errorLogService = errorLogService;
        this.overrideHost = overrideHost;
        this.overridePort = overridePort;
    }

    private JavaMailSender createDynamicMailSender() {
        EmailConfig config = emailConfigService.getConfig();
        if (config == null) {
            throw new IllegalStateException("SMTP Configuration not found in database.");
        }

        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();

        if (overrideHost != null && !overrideHost.isBlank()) {
            // Dev only: every e-mail is captured by the local inbox (Mailpit), never sent for real.
            mailSender.setHost(overrideHost);
            mailSender.setPort(overridePort);
            log.debug("SMTP override active: {}:{}", overrideHost, overridePort);
        } else {
            mailSender.setHost(config.getMailHost());
            mailSender.setPort(config.getMailPort());
        }

        mailSender.setUsername(configService.get("spring.mail.username", ""));
        mailSender.setPassword(configService.get("spring.mail.password", ""));

        Properties props = mailSender.getJavaMailProperties();
        props.put("mail.transport.protocol", "smtp");
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.debug", "false");

        return mailSender;
    }

    /**
     * Delivers a queued e-mail. The body is wrapped by {@link EmailRenderPipeline#renderFinal},
     * the same path used by the admin preview.
     *
     * @param email queued e-mail (subject and body already substituted)
     * @throws MessagingException when the MIME message cannot be built
     */
    public void sendEmail(EmailQueue email) throws MessagingException {
        RenderedEmail rendered = renderPipeline.renderFinal(
                email.getSubject(), email.getContent(), email.getPreheader(), email.getSignatureId(),
                email.getRecipient());
        deliver(email.getRecipient(), rendered);
    }

    /**
     * Sends an already rendered e-mail through the configured SMTP server.
     *
     * @param recipient destination address
     * @param rendered  final e-mail (subject, HTML, unsubscribe link)
     * @throws MessagingException when the MIME message cannot be built
     */
    public void deliver(String recipient, RenderedEmail rendered) throws MessagingException {
        JavaMailSender mailSender = createDynamicMailSender();
        EmailConfig emailSettings = emailConfigService.getConfig();

        log.info("Sending email to {} - Subject: {}", PiiMaskingUtil.maskEmail(recipient), rendered.subject());

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        String senderEmail = emailSettings.getMailSenderAddress();
        String senderName = emailSettings.getMailSenderName();
        if (senderName == null || senderName.isBlank()) {
            // Nome do remetente padrão = nome da loja (cadastro da empresa).
            senderName = brand().storeName();
        }

        try {
            helper.setFrom(senderEmail, senderName);
        } catch (UnsupportedEncodingException exception) {
            helper.setFrom(senderEmail);
        }

        helper.setTo(recipient);
        helper.setSubject(rendered.subject());
        helper.setText(rendered.html(), true);

        message.addHeader("List-Unsubscribe", "<" + rendered.unsubscribeLink() + ">");
        message.addHeader("List-Unsubscribe-Post", "List-Unsubscribe=One-Click");

        try {
            mailSender.send(message);
        } catch (Exception exception) {
            errorLogService.logSystemError(exception, null, null);
            throw exception;
        }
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

package com.atelie.ecommerce.application.service.marketing;

import java.io.UnsupportedEncodingException;
import java.util.Properties;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.domain.marketing.model.EmailConfig;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private final DynamicConfigService configService;
    private final EmailSignatureService signatureService;
    private final EmailConfigService emailConfigService;

    public EmailService(DynamicConfigService configService,
            EmailSignatureService signatureService,
            EmailConfigService emailConfigService) {
        this.configService = configService;
        this.signatureService = signatureService;
        this.emailConfigService = emailConfigService;
    }

    private JavaMailSender createDynamicMailSender() {
        EmailConfig config = emailConfigService.getConfig();
        if (config == null) {
            throw new IllegalStateException("SMTP Configuration not found in database.");
        }

        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        
        // Host, Porta e Usuário vêm do Banco de Dados (Configuração Dinâmica)
        mailSender.setHost(config.getMailHost());
        mailSender.setPort(config.getMailPort());
        mailSender.setUsername(config.getMailUsername());

        // A Senha/Token vem exclusivamente do Ambiente (.env / System Property) por segurança
        // Não salvamos a senha no banco de dados.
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

        log.info("Sending email to {} - Subject: {}", email.getRecipient(), email.getSubject());

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        String senderEmail = emailSettings.getMailSenderAddress();
        String senderName = emailSettings.getMailSenderName();
        String frontendUrl = configService.requireString("app.frontend-url");

        try {
            helper.setFrom(senderEmail, senderName);
        } catch (UnsupportedEncodingException e) {
            helper.setFrom(senderEmail);
        }

        helper.setTo(email.getRecipient());
        helper.setSubject(email.getSubject());

        String content = email.getContent();
        if (email.getSignatureId() != null) {
            try {
                var signature = signatureService.findById(email.getSignatureId());
                if (signature != null) {
                    content += "<br><br>" + signatureService.generateHtml(signature);
                }
            } catch (Exception e) {
                log.warn("Could not load signature {}: {}", email.getSignatureId(), e.getMessage());
            }
        }

        helper.setText(content, true); // true = HTML

        // Add List-Unsubscribe header dynamically
        String unsubscribeLink = frontendUrl + "/unsubscribe";
        message.addHeader("List-Unsubscribe", "<" + unsubscribeLink + ">");

        mailSender.send(message);
    }
}

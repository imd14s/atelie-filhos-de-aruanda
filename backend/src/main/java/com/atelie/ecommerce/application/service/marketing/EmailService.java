package com.atelie.ecommerce.application.service.marketing;

import java.io.UnsupportedEncodingException;
import java.util.Properties;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.core.util.PiiMaskingUtil;
import com.atelie.ecommerce.domain.marketing.model.EmailConfig;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;

@Service
public class EmailService {

	private static final Logger log = LoggerFactory.getLogger(EmailService.class);
	private final DynamicConfigService configService;
	private final EmailSignatureService signatureService;
	private final EmailConfigService emailConfigService;

	public EmailService(DynamicConfigService configService, EmailSignatureService signatureService,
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

        // Host e Porta vêm do Banco de Dados (Configuração Dinâmica)
        mailSender.setHost(config.getMailHost());
        mailSender.setPort(config.getMailPort());

        // Username e Password vêm exclusivamente do Ambiente (.env / System Property)
        // por segurança — não salvamos credenciais no banco de dados.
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
		String unsubscribeLink = frontendUrl + "/unsubscribe";

		String cardHtml = EmailTemplateRenderer.renderLayout(
				bodyContent, logoUrl, frontendUrl, unsubscribeLink, signatureHtml);

		helper.setText(cardHtml, true); // true = HTML

		// Add List-Unsubscribe header dynamically
		message.addHeader("List-Unsubscribe", "<" + unsubscribeLink + ">");

		mailSender.send(message);
	}
}

package com.atelie.ecommerce.application.service.marketing;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.service.company.BrandIdentity;
import com.atelie.ecommerce.application.service.company.BrandIdentityService;
import com.atelie.ecommerce.core.util.PiiMaskingUtil;
import com.atelie.ecommerce.domain.marketing.dto.EmailContext;
import com.atelie.ecommerce.domain.marketing.gateway.EmailQueueGateway;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;

@Service
@RequiredArgsConstructor
@Slf4j
public class CommunicationService {

	/**
	 * Placeholders whose values are HTML built by the system itself
	 * (EmailTemplateRenderer) and therefore must not be escaped.
	 */
	static final Set<String> TRUSTED_HTML_KEYS = Set.of("order_items");

	private final EmailQueueService emailQueueService;
	private final EmailQueueGateway emailQueueGateway;
	private final EmailTemplateService templateService;
	private final EmailService emailService;
	private BrandIdentityService brandIdentityService;

	@Transactional
	public void sendAutomation(AutomationType type, String recipient, EmailContext context) {
		Map<String, Object> contextMap = emailContextToMap(context);
		sendAutomation(type, recipient, contextMap, getDefaultPriority());
	}

	@Transactional
	public void sendAutomation(AutomationType type, String recipient, EmailContext context,
			EmailQueue.EmailPriority priority) {
		Map<String, Object> contextMap = emailContextToMap(context);
		sendAutomation(type, recipient, contextMap, priority);
	}

	private EmailQueue.EmailPriority getDefaultPriority() {
		return EmailQueue.EmailPriority.HIGH;
	}

	private Map<String, Object> emailContextToMap(EmailContext context) {
		Map<String, Object> contextMap = new HashMap<>();
		if (context.name() != null)
			contextMap.put("name", context.name());
		if (context.code() != null)
			contextMap.put("code", context.code());
		if (context.resetLink() != null)
			contextMap.put("reset_link", context.resetLink());
		if (context.orderId() != null)
			contextMap.put("order_id", context.orderId());
		if (context.customerName() != null)
			contextMap.put("customer_name", context.customerName());
		if (context.productName() != null)
			contextMap.put("product_name", context.productName());
		if (context.totalAmount() != null)
			contextMap.put("total_amount", context.totalAmount().toString());
		if (context.trackingUrl() != null)
			contextMap.put("tracking_url", context.trackingUrl());
		if (context.reason() != null)
			contextMap.put("reason", context.reason());
		if (context.subject() != null)
			contextMap.put("subject", context.subject());
		if (context.customerMessage() != null)
			contextMap.put("customer_message", context.customerMessage());
		if (context.replyContent() != null)
			contextMap.put("reply_content", context.replyContent());
		if (context.statusMessage() != null)
			contextMap.put("status_message", context.statusMessage());
		if (context.checkoutLink() != null)
			contextMap.put("checkout_link", context.checkoutLink());
		if (context.userName() != null)
			contextMap.put("user_name", context.userName());
		if (context.articleTitle() != null)
			contextMap.put("article_title", context.articleTitle());
		if (context.commentContent() != null)
			contextMap.put("comment_content", context.commentContent());
		if (context.authorName() != null)
			contextMap.put("author_name", context.authorName());
		if (context.rating() != null)
			contextMap.put("rating", context.rating());
		if (context.productLink() != null)
			contextMap.put("product_link", context.productLink());
		if (context.discountPercentage() != null)
			contextMap.put("discount_percentage", context.discountPercentage().toString());
		if (context.newPrice() != null)
			contextMap.put("new_price", context.newPrice().toString());
		return contextMap;
	}

	@Transactional
	public void sendAutomation(AutomationType type, String recipient, Map<String, Object> context) {
		sendAutomation(type, recipient, context, getDefaultPriority());
	}

	@Transactional
	public void sendAutomation(AutomationType type, String recipient, Map<String, Object> context,
			EmailQueue.EmailPriority priority) {
		log.info("Processando automação {} para {} com prioridade {}", type, PiiMaskingUtil.maskEmail(recipient), priority);

		EmailTemplate template = templateService.getByAutomationType(type);

		String subject;
		String content;
		String preheader = null;
		UUID signatureId = null;

		if (template != null) {
			subject = template.getSubject();
			content = template.getContent();
			preheader = template.getPreheader();
			signatureId = template.getSignatureId();
		} else {
			log.info("Caindo no fallback (padrão) para o tipo de automação: {}", type);
			DefaultTemplate defaultTpl = getDefaultTemplate(type, context);
			if (defaultTpl == null) {
				log.warn(
						"Nenhum template ativo e NENHUM FALLBACK encontrado para a automação: {}. O e-mail não será enviado.",
						type);
				return;
			}
			subject = defaultTpl.subject;
			content = defaultTpl.content;
		}

		if (context != null) {
			for (Map.Entry<String, Object> entry : context.entrySet()) {
				String value = entry.getValue() != null ? entry.getValue().toString() : "";
				subject = subject.replace("{{{" + entry.getKey() + "}}}", value);
				subject = subject.replace("{{" + entry.getKey() + "}}", value);
			}
		}

		if (emailQueueGateway.existsByRecipientAndSubject(recipient, subject)) {
			log.warn("E-mail com assunto '{}' já existe para {}. Ignorando duplicata.", subject, PiiMaskingUtil.maskEmail(recipient));
			return;
		}

		if (context != null) {
			for (Map.Entry<String, Object> entry : context.entrySet()) {
				String value = toBodyValue(entry.getKey(), entry.getValue());
				content = content.replace("{{{" + entry.getKey() + "}}}", value);
				content = content.replace("{{" + entry.getKey() + "}}", value);
			}
		}

		String finalPreheader = preheader == null || preheader.isBlank()
				? null
				: EmailRenderPipeline.substituteSubject(preheader, context);

		EmailQueue email = EmailQueue.builder().recipient(recipient).subject(subject).content(content)
				.preheader(finalPreheader)
				.priority(priority != null ? priority : EmailQueue.EmailPriority.LOW)
				.status(priority == EmailQueue.EmailPriority.HIGH
						? EmailQueue.EmailStatus.PROCESSING
						: EmailQueue.EmailStatus.PENDING)
				.type(type.name()).signatureId(signatureId).build();

		EmailQueue savedEmail = emailQueueService.save(email);

		log.info("E-mail de automação {} enfileirado para {} com ID {}", type, PiiMaskingUtil.maskEmail(recipient), savedEmail.getId());

		if (savedEmail.getPriority() == EmailQueue.EmailPriority.HIGH) {
			try {
				log.info("Iniciando envio síncrono imediato para {}", PiiMaskingUtil.maskEmail(recipient));
				savedEmail.setLastAttemptAt(LocalDateTime.now());
				emailService.sendEmail(savedEmail);

				savedEmail.setStatus(EmailQueue.EmailStatus.SENT);
				savedEmail.setSentAt(LocalDateTime.now());
				savedEmail.setLastAttemptAt(LocalDateTime.now());
				emailQueueGateway.save(savedEmail);
				log.info("Envio síncrono imediato concluído para {}", PiiMaskingUtil.maskEmail(recipient));
        } catch (Exception exception) {
            log.error("Falha no envio imediato para {}: {}. O e-mail voltará para PENDING para o Job.",
                    PiiMaskingUtil.maskEmail(recipient), exception.getMessage());
            savedEmail.setStatus(EmailQueue.EmailStatus.PENDING);
            savedEmail.setLastError(exception.getMessage());
				emailQueueGateway.save(savedEmail);
			}
		}
	}

	/**
	 * Converts a context value into the text inserted in the e-mail HTML body.
	 * Values are HTML-escaped so customer-typed data (name, contact message,
	 * comments, reviews) cannot inject links or markup; only keys listed in
	 * {@link #TRUSTED_HTML_KEYS} (HTML generated by the system) are kept as-is.
	 *
	 * @param contextKey   placeholder name
	 * @param contextValue placeholder value (may be null)
	 * @return safe value for the HTML body; empty string when null
	 */
	static String toBodyValue(String contextKey, Object contextValue) {
		String value = contextValue != null ? contextValue.toString() : "";
		return TRUSTED_HTML_KEYS.contains(contextKey) ? value : EmailTemplateRenderer.escapeHtml(value);
	}

	private record DefaultTemplate(String subject, String content) {
	}

	private DefaultTemplate getDefaultTemplate(AutomationType type, Map<String, Object> context) {
		Map<String, Object> bodyContext = new HashMap<>(context != null ? context : Map.of());
		bodyContext.putIfAbsent(EmailTemplateRenderer.STORE_NAME_KEY, brand().storeName());
		String body = EmailTemplateRenderer.renderBody(type, bodyContext);
		if (body == null) {
			return null;
		}
		return switch (type) {
			case USER_VERIFY -> new DefaultTemplate("Bem-vindo ao nosso Ateli\u00ea!", body);
			case ORDER_CONFIRM -> new DefaultTemplate("Recebemos seu pedido #{{{order_id}}}", body);
			case ORDER_PAYMENT_CONFIRMED -> new DefaultTemplate("Pagamento aprovado! Pedido #{{{order_id}}}", body);
			case PASSWORD_RESET -> new DefaultTemplate("Redefini\u00e7\u00e3o de senha solicitada", body);
			case AFFILIATE_INVITE -> new DefaultTemplate("Seja bem-vindo ao time!", body);
			case PASSWORD_CHANGE -> new DefaultTemplate("Sua senha foi alterada", body);
			case NEWSLETTER_CONFIRM -> new DefaultTemplate("Bem-vindo \u00e0 nossa lista!", body);
			case ORDER_OUT_FOR_DELIVERY -> new DefaultTemplate("Seu pedido #{{{order_id}}} est\u00e1 a caminho!", body);
			case ORDER_SHIPPED -> new DefaultTemplate("Pedido #{{{order_id}}} foi enviado!", body);
			case PRODUCT_PRICE_DROP -> new DefaultTemplate("O pre\u00e7o baixou! {{{product_name}}} com {{{discount_percentage}}}% OFF", body);
			case ORDER_DELIVERED -> new DefaultTemplate("Sua encomenda #{{{order_id}}} chegou!", body);
			case ORDER_CANCELLED -> new DefaultTemplate("Pedido #{{{order_id}}} cancelado", body);
			case CRM_REPLY -> new DefaultTemplate("Temos uma resposta para voc\u00ea!", body);
			case PAYMENT_REJECTED -> new DefaultTemplate("Pagamento n\u00e3o aprovado - Pedido #{{{order_id}}}", body);
			case BLOG_COMMENT_REPLY -> new DefaultTemplate("Respondemos seu coment\u00e1rio!", body);
			case STAFF_ORDER_PLACED -> new DefaultTemplate("Novo pedido realizado - #{{{order_id}}}", body);
			case STAFF_ORDER_PAYMENT_CONFIRMED -> new DefaultTemplate("Pagamento confirmado - Pedido #{{{order_id}}}", body);
			case STAFF_ORDER_SHIPPED -> new DefaultTemplate("Pedido #{{{order_id}}} foi enviado", body);
			case STAFF_ORDER_OUT_FOR_DELIVERY -> new DefaultTemplate("Pedido #{{{order_id}}} saiu para entrega", body);
			case STAFF_ORDER_DELIVERED -> new DefaultTemplate("Pedido #{{{order_id}}} foi entregue", body);
			case STAFF_ORDER_CANCELLED -> new DefaultTemplate("Pedido #{{{order_id}}} cancelado no sistema", body);
			case STAFF_BLOG_COMMENT -> new DefaultTemplate("Novo coment\u00e1rio no blog", body);
			case STAFF_PRODUCT_REVIEW -> new DefaultTemplate("Nova avalia\u00e7\u00e3o de produto", body);
			case ADMIN_NEW_CONTACT -> new DefaultTemplate("Nova mensagem de contato", body);
			// P1
			case STAFF_PAYMENT_INCONSISTENCY -> new DefaultTemplate("ALERTA CRÍTICO: inconsistência de pagamento", body);
			case STAFF_ORDER_PAYMENT_UPDATE_FAILED -> new DefaultTemplate("ALERTA CRÍTICO: falha ao atualizar pedido pós-pagamento", body);
			case STAFF_WEBHOOK_INVALID_SIGNATURE -> new DefaultTemplate("ALERTA CRÍTICO: assinatura de webhook inválida", body);
			case STAFF_STOCK_NEGATIVE -> new DefaultTemplate("ALERTA CRÍTICO: estoque negativo", body);
			case STAFF_INVOICE_EMISSION_FAILED -> new DefaultTemplate("ALERTA CRÍTICO: falha na emissão de nota fiscal", body);
			case STAFF_EMAIL_DELIVERY_FAILED -> new DefaultTemplate("ALERTA CRÍTICO: falha no envio de e-mail", body);
			case STAFF_DATABASE_OR_STORAGE_UNAVAILABLE -> new DefaultTemplate("ALERTA CRÍTICO: banco/storage indisponível", body);
			case STAFF_SECURITY_BRUTE_FORCE -> new DefaultTemplate("ALERTA CRÍTICO: brute force detectado", body);
			case STAFF_SECURITY_TOKEN_REUSE -> new DefaultTemplate("ALERTA CRÍTICO: reúso de token detectado", body);
			// P2
			case STAFF_ALL_SHIPPING_PROVIDERS_FAILED -> new DefaultTemplate("ALERTA ALTO: providers de frete falharam", body);
			case STAFF_SHIPPING_LABEL_FAILED -> new DefaultTemplate("ALERTA ALTO: falha ao gerar etiqueta", body);
			case STAFF_SHIPPING_WEBHOOK_FAILED -> new DefaultTemplate("ALERTA ALTO: webhook de frete não processado", body);
			case STAFF_LOW_STOCK_ALERT -> new DefaultTemplate("ALERTA ALTO: estoque baixo", body);
			case STAFF_SUBSCRIPTION_RENEWAL_FAILED -> new DefaultTemplate("ALERTA ALTO: falha na renovação de assinatura", body);
			case STAFF_SCHEDULER_FAILURE -> new DefaultTemplate("ALERTA ALTO: falha em job agendado", body);
			case STAFF_RATE_LIMIT_ABUSE -> new DefaultTemplate("ALERTA ALTO: abuso de rate limit", body);
			// P3
			case STAFF_METHOD_NOT_ALLOWED_SCAN -> new DefaultTemplate("ALERTA MÉDIO: scan de métodos", body);
			case STAFF_CROSS_APP_ACCESS_ATTEMPT -> new DefaultTemplate("ALERTA MÉDIO: acesso cross-app", body);
			case STAFF_COUPON_ABUSE -> new DefaultTemplate("ALERTA MÉDIO: abuso de cupom", body);
			case STAFF_MEDIA_NOT_FOUND -> new DefaultTemplate("ALERTA MÉDIO: mídia não encontrada", body);
			default -> new DefaultTemplate("Ateli\u00ea Filhos de Aruanda", body);
		};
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

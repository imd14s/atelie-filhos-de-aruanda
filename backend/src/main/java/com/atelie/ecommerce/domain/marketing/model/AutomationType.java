package com.atelie.ecommerce.domain.marketing.model;

import lombok.Getter;

@Getter
public enum AutomationType {
	NEWSLETTER_CONFIRM("Confirmação de inscrição na newsletter."), USER_VERIFY(
			"Verificação de conta de novo usuário."), ORDER_CONFIRM(
					"Confirmação de recebimento de novo pedido."), ORDER_PAYMENT_CONFIRMED(
							"Notificação de confirmação de pagamento do pedido."), PASSWORD_RESET(
									"Recuperação de acesso e troca de senha."), PASSWORD_CHANGE(
											"Notificação de alteração de senha da conta."), PRODUCT_PRICE_DROP(
													"Notificação de baixa de preço de produto favoritado."), CAMPAIGN(
															"Disparo de campanhas de marketing manuais."), ORDER_OUT_FOR_DELIVERY(
																	"Notificação de que o pedido saiu para entrega."), ORDER_SHIPPED(
																			"Notificação de que o pedido foi enviado/postado."), ORDER_DELIVERED(
																					"Notificação de que o pedido foi entregue com sucesso."), ORDER_CANCELLED(
																							"Notificação de cancelamento do pedido."), CRM_REPLY(
																									"Resposta ao contato do cliente."), BLOG_COMMENT_REPLY(
																											"Resposta ao comentário no blog."), ADMIN_NEW_CONTACT(
																													"Alerta de nova mensagem recebida no formulário de contato."), PAYMENT_REJECTED(
																															"Notificação de que o pagamento foi rejeitado."), AFFILIATE_INVITE(
																																	"Convite para ativação de conta de afiliado."), STAFF_ORDER_PLACED(
																																			"Alerta para equipe: Novo pedido realizado."), STAFF_ORDER_PAYMENT_CONFIRMED(
																																					"Alerta para equipe: Pagamento confirmado."), STAFF_ORDER_SHIPPED(
																																							"Alerta para equipe: Pedido enviado."), STAFF_ORDER_OUT_FOR_DELIVERY(
																																									"Alerta para equipe: Pedido saiu para entrega."), STAFF_ORDER_DELIVERED(
																																											"Alerta para equipe: Pedido entregue."), STAFF_ORDER_CANCELLED(
																																													"Alerta para equipe: Pedido cancelado."), STAFF_BLOG_COMMENT(
																																							"Alerta para equipe: Novo comentário pendente no blog."), STAFF_PRODUCT_REVIEW(
																																									"Alerta para equipe: Nova avaliação de produto recebida."),
	// P1 - Crítico
	STAFF_PAYMENT_INCONSISTENCY("Alerta crítico: inconsistência de pagamento."),
	STAFF_ORDER_PAYMENT_UPDATE_FAILED("Alerta crítico: falha ao atualizar pedido pós-pagamento."),
	STAFF_WEBHOOK_INVALID_SIGNATURE("Alerta crítico: assinatura de webhook inválida."),
	STAFF_STOCK_NEGATIVE("Alerta crítico: estoque negativo."),
	STAFF_INVOICE_EMISSION_FAILED("Alerta crítico: falha na emissão de nota fiscal."),
	STAFF_EMAIL_DELIVERY_FAILED("Alerta crítico: falha no envio de e-mail."),
	STAFF_DATABASE_OR_STORAGE_UNAVAILABLE("Alerta crítico: banco/storage indisponível."),
	STAFF_SECURITY_BRUTE_FORCE("Alerta crítico: brute force detectado."),
	STAFF_SECURITY_TOKEN_REUSE("Alerta crítico: reúso de token detectado."),
	// P2 - Alto
	STAFF_ALL_SHIPPING_PROVIDERS_FAILED("Alerta alto: todos os providers de frete falharam."),
	STAFF_SHIPPING_LABEL_FAILED("Alerta alto: falha ao gerar etiqueta."),
	STAFF_SHIPPING_WEBHOOK_FAILED("Alerta alto: webhook de frete não processado."),
	STAFF_LOW_STOCK_ALERT("Alerta alto: estoque baixo."),
	STAFF_SUBSCRIPTION_RENEWAL_FAILED("Alerta alto: falha na renovação de assinatura."),
	STAFF_SCHEDULER_FAILURE("Alerta alto: falha em job agendado."),
	STAFF_RATE_LIMIT_ABUSE("Alerta alto: abuso de rate limit."),
	// P3 - Médio
	STAFF_METHOD_NOT_ALLOWED_SCAN("Alerta médio: scan de métodos não permitidos."),
	STAFF_CROSS_APP_ACCESS_ATTEMPT("Alerta médio: tentativa de acesso cross-app."),
	STAFF_COUPON_ABUSE("Alerta médio: abuso de cupom."),
	STAFF_MEDIA_NOT_FOUND("Alerta médio: mídia não encontrada.");

	private final String description;

	AutomationType(String description) {
		this.description = description;
	}
}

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
																																									"Alerta para equipe: Nova avaliação de produto recebida.");

	private final String description;

	AutomationType(String description) {
		this.description = description;
	}
}

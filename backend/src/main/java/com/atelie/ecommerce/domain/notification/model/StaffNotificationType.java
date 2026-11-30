package com.atelie.ecommerce.domain.notification.model;

import lombok.Getter;

@Getter
public enum StaffNotificationType {
	// Existentes
	ORDER_PLACED("Novo Pedido Realizado"), ORDER_CANCELLED("Pedido Cancelado"), ORDER_PAYMENT_CONFIRMED(
			"Pagamento Confirmado"), ORDER_SHIPPED("Pedido Enviado"), ORDER_OUT_FOR_DELIVERY(
					"Pedido Saiu para Entrega"), ORDER_DELIVERED("Pedido Entregue"), NEW_BLOG_COMMENT(
							"Novo Comentário no Blog"), NEW_PRODUCT_REVIEW("Nova Avaliação de Produto"), NEW_CONTACT_MESSAGE(
									"Nova Mensagem de Contato"),
	// P1 - Crítico
	PAYMENT_INCONSISTENCY("Inconsistência de Pagamento"), ORDER_PAYMENT_UPDATE_FAILED(
			"Falha ao Atualizar Pedido Pós-Pagamento"), WEBHOOK_INVALID_SIGNATURE(
					"Assinatura de Webhook Inválida"), STOCK_NEGATIVE(
							"Estoque Negativo / Falha ao Decrementar"), INVOICE_EMISSION_FAILED(
									"Falha na Emissão de Nota Fiscal"), EMAIL_DELIVERY_FAILED(
											"Falha no Envio de E-mail"), DATABASE_OR_STORAGE_UNAVAILABLE(
													"Banco/Storage Indisponível"), SECURITY_BRUTE_FORCE(
															"Brute Force Detectado"), SECURITY_TOKEN_REUSE(
																	"Reúso de Token Detectado"),
	// P2 - Alto
	ALL_SHIPPING_PROVIDERS_FAILED("Todos os Providers de Frete Falharam"), SHIPPING_LABEL_FAILED(
			"Falha ao Gerar Etiqueta"), SHIPPING_WEBHOOK_FAILED(
					"Webhook de Frete Não Processado"), LOW_STOCK_ALERT(
							"Estoque Baixo"), SUBSCRIPTION_RENEWAL_FAILED(
									"Falha na Renovação de Assinatura"), SCHEDULER_FAILURE(
											"Falha em Job Agendado"), RATE_LIMIT_ABUSE(
													"Abuso de Rate Limit"),
	// P3 - Médio
	METHOD_NOT_ALLOWED_SCAN("Scan de Métodos Não Permitidos"), CROSS_APP_ACCESS_ATTEMPT(
			"Tentativa de Acesso Cross-App"), COUPON_ABUSE(
					"Abuso de Cupom"), MEDIA_NOT_FOUND("Mídia Não Encontrada");

	private final String description;

	StaffNotificationType(String description) {
		this.description = description;
	}
}

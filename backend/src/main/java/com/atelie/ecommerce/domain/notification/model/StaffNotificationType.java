package com.atelie.ecommerce.domain.notification.model;

import lombok.Getter;

@Getter
public enum StaffNotificationType {
ORDER_PLACED("Novo Pedido Realizado"), ORDER_CANCELLED("Pedido Cancelado"), ORDER_PAYMENT_CONFIRMED(
"Pagamento Confirmado"), ORDER_SHIPPED("Pedido Enviado"), ORDER_OUT_FOR_DELIVERY(
"Pedido Saiu para Entrega"), ORDER_DELIVERED("Pedido Entregue"), NEW_BLOG_COMMENT(
"Novo Comentário no Blog"), NEW_PRODUCT_REVIEW("Nova Avaliação de Produto"), NEW_CONTACT_MESSAGE(
"Nova Mensagem de Contato");

	private final String description;

	StaffNotificationType(String description) {
		this.description = description;
	}
}

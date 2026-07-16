package com.atelie.ecommerce.domain.shipping.gateway;

import java.util.Map;
import java.util.Optional;

import com.atelie.ecommerce.domain.order.model.Order;

public interface ShippingGateway {
	/**
	 * Adiciona um pedido ao carrinho do provedor de frete.
	 * 
	 * @param order O pedido a ser processado
	 * @param sellerData Dados do remetente (seller)
	 * @return O ID externo gerado pelo provedor, se disponível
	 */
	Optional<String> addToCart(Order order, Map<String, Object> sellerData);

	/**
	 * Realiza o checkout (compra) da etiqueta de frete.
	 * 
	 * @param shippingExternalId O ID externo do frete
	 * @return true se o checkout foi bem-sucedido
	 */
	boolean checkout(String shippingExternalId);

	/**
	 * Gera a URL para impressão da etiqueta.
	 * 
	 * @param shippingExternalId O ID externo do frete
	 * @return A URL da etiqueta para impressão, se gerada
	 */
	Optional<String> generateLabelUrl(String shippingExternalId);

	/**
	 * Gera a etiqueta após o checkout. Passo obrigatório antes da impressão.
	 * 
	 * @param shippingExternalId O ID externo do frete (retornado pelo addToCart)
	 * @return true se a geração foi bem-sucedida
	 */
	boolean generateLabel(String shippingExternalId);

	/**
	 * Captura o código de rastreio da transportadora para uma etiqueta.
	 * 
	 * @param shippingExternalId O ID externo do frete
	 * @return O código de rastreio, se disponível
	 */
	Optional<String> fetchTrackingCode(String shippingExternalId);
}

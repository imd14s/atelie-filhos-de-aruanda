package com.atelie.ecommerce.domain.outdoor.model;

/**
 * Tipos de destino possíveis para o clique em um banner do outdoor.
 */
public enum OutdoorLinkType {

	/** Leva à página da variante de produto escolhida pelo administrador. */
	VARIANT,

	/** Leva a uma URL digitada pelo administrador (interna ou externa). */
	CUSTOM_URL;
}

package com.atelie.ecommerce.domain.fiscal.model;

/**
 * Ambiente da Sefaz em que a NF-e é transmitida.
 *
 * <p>
 * Em {@link #HOMOLOGATION} as notas não têm valor fiscal (uso para testes); em
 * {@link #PRODUCTION} as notas têm valor fiscal.
 * </p>
 */
public enum FiscalEnvironment {
	HOMOLOGATION, PRODUCTION
}

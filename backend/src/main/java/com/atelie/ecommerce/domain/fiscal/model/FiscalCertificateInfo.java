package com.atelie.ecommerce.domain.fiscal.model;

import java.time.OffsetDateTime;

/**
 * Dados públicos extraídos do certificado A1.
 *
 * @param holder          nome do titular
 * @param companyDocument CNPJ encontrado no certificado (pode ser nulo)
 * @param expiresAt       fim da validade
 */
public record FiscalCertificateInfo(String holder, String companyDocument, OffsetDateTime expiresAt) {
}

package com.atelie.ecommerce.application.dto.order;

import lombok.Builder;
import lombok.Getter;



/**
 * DTO para resposta de geração de etiqueta de logística reversa.
 * Substitui o uso de Map genérico para garantir um contrato de API profissional e tipado.
 */
@Getter
@Builder
public class OrderReverseLabelResponse {
    private String trackingCode;
    private String status;
    private String message;
    private String labelUrl;
    private boolean error;

    public static OrderReverseLabelResponse success(String trackingCode, String labelUrl) {
        return OrderReverseLabelResponse.builder()
                .trackingCode(trackingCode)
                .labelUrl(labelUrl)
                .status("CREATED")
                .error(false)
                .build();
    }

    public static OrderReverseLabelResponse failure(String message) {
        return OrderReverseLabelResponse.builder()
                .message(message)
                .status("ERROR")
                .error(true)
                .build();
    }
}

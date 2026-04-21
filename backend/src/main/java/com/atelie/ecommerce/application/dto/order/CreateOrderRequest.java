package com.atelie.ecommerce.application.dto.order;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;



public record CreateOrderRequest(
                @NotBlank(message = "Source é obrigatório") String source,

                @NotBlank(message = "External ID é obrigatório") String externalId,

                @NotBlank(message = "Nome do cliente é obrigatório") String customerName,

                @NotBlank(message = "E-mail do cliente é obrigatório") String customerEmail,

                @NotEmpty(message = "Lista de itens não pode ser vazia") @Valid List<CreateOrderItemRequest> items,

                String shippingStreet,
                String shippingNumber,
                String shippingComplement,
                String shippingNeighborhood,
                String shippingCity,
                String shippingState,
                String shippingZipCode,
                java.math.BigDecimal shippingCost,
                String shippingProvider,
                String shippingServiceId,
                String paymentMethod,
                java.math.BigDecimal discount,
                String couponCode,
                java.util.UUID userId,
                String utmSource,
                String utmMedium,
                String utmCampaign,
                String customerDocument,
                String customerPhone,
                Integer installments) {
}
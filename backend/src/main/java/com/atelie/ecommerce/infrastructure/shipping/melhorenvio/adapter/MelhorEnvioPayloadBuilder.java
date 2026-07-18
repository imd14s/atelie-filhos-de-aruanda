package com.atelie.ecommerce.infrastructure.shipping.melhorenvio.adapter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

/**
 * Shared utility for building Melhor Envio API payloads.
 * Extracted from MelhorEnvioGatewayAdapter and MelhorEnvioDriver to avoid
 * duplication of the volume calculation, address mapping, and options building.
 */
public final class MelhorEnvioPayloadBuilder {

    private static final Logger log = LoggerFactory.getLogger(MelhorEnvioPayloadBuilder.class);

    private MelhorEnvioPayloadBuilder() {
    }

    /**
     * Builds the "from" (sender) section of the payload from seller config.
     */
    public static Map<String, Object> buildFrom(Map<String, Object> seller, String sellerCep) {
        Map<String, Object> from = new HashMap<>();
        from.put("name", seller.getOrDefault("name", ""));
        from.put("email", seller.getOrDefault("email", ""));
        from.put("phone", seller.getOrDefault("phone", ""));
        from.put("document", seller.getOrDefault("document", ""));
        String companyDocument = (String) seller.get("company_document");
        if (companyDocument != null && !companyDocument.isBlank()) {
            from.put("company_document", companyDocument);
        }
        String stateRegister = (String) seller.getOrDefault("state_register", "ISENTO");
        if (stateRegister != null && !stateRegister.isBlank()) {
            from.put("state_register", stateRegister);
        }
        from.put("address", seller.getOrDefault("address", ""));
        from.put("number", seller.getOrDefault("number", ""));
        from.put("complement", seller.getOrDefault("complement", ""));
        from.put("district", seller.getOrDefault("district", ""));
        from.put("city", seller.getOrDefault("city", ""));
        from.put("state_abbr", seller.getOrDefault("state", ""));
        from.put("postal_code", sellerCep);
        return from;
    }

    /**
     * Builds the "to" (recipient) section from an Order.
     */
    public static Map<String, Object> buildToFromOrder(Order order) {
        Map<String, Object> recipient = new HashMap<>();
        recipient.put("name", order.getCustomerName() != null ? order.getCustomerName() : "");
        recipient.put("email", order.getCustomerEmail() != null ? order.getCustomerEmail() : "");
        recipient.put("phone", order.getCustomerPhone() != null ? order.getCustomerPhone() : "");
        recipient.put("document", order.getCustomerDocument() != null ? order.getCustomerDocument() : "");
        String stateRegister = order.getCustomerStateRegister();
        recipient.put("state_register", stateRegister != null && !stateRegister.isBlank() ? stateRegister : "ISENTO");
        recipient.put("country_id", "BR");
        recipient.put("address", order.getShippingStreet() != null ? order.getShippingStreet() : "");
        recipient.put("number", order.getShippingNumber() != null ? order.getShippingNumber() : "");
        recipient.put("complement", order.getShippingComplement() != null ? order.getShippingComplement() : "");
        recipient.put("district", order.getShippingNeighborhood() != null ? order.getShippingNeighborhood() : "");
        recipient.put("city", order.getShippingCity() != null ? order.getShippingCity() : "");
        recipient.put("state_abbr", order.getShippingState() != null ? order.getShippingState() : "");
        recipient.put("postal_code", order.getShippingZipCode() != null ? order.getShippingZipCode() : "");
        return recipient;
    }

    /**
     * Builds products list from an Order and calculates total insurance value.
     */
    public static List<Map<String, Object>> buildProducts(Order order, BigDecimal[] insuranceValueOut) {
        List<Map<String, Object>> products = new ArrayList<>();
        BigDecimal insuranceTotal = BigDecimal.ZERO;
        for (var item : order.getItems()) {
            Map<String, Object> productData = new HashMap<>();
            productData.put("name", item.getProductName());
            productData.put("quantity", item.getQuantity());
            productData.put("unitary_value", item.getPrice());
            products.add(productData);
            if (item.getPrice() != null && item.getQuantity() != null) {
                insuranceTotal = insuranceTotal.add(
                        item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
            }
        }
        if (insuranceValueOut != null && insuranceValueOut.length > 0) {
            insuranceValueOut[0] = insuranceTotal;
        }
        return products;
    }

    /**
     * Builds volumes from an Order, one per item unit, respecting carrier limits.
     * Looks up product dimensions from the database.
     *
     * @return list of volume maps with weight(kg), height(cm), width(cm), length(cm)
     * @throws IllegalStateException if no valid volumes can be built
     */
    public static List<Map<String, Object>> buildVolumes(Order order, JpaProductRepository productRepository) {
        List<Map<String, Object>> volumes = new ArrayList<>();
        boolean hasValidVolume = false;

        for (var item : order.getItems()) {
            if (item.getProductId() == null)
                continue;
            try {
                ProductEntity product = productRepository.findById(UUID.fromString(item.getProductId())).orElse(null);
                if (product == null)
                    continue;

                double quantity = item.getQuantity() != null ? item.getQuantity().doubleValue() : 1;
                double itemWeight = product.getWeight() != null ? product.getWeight().doubleValue() : 0;
                double itemHeight = product.getHeight() != null ? product.getHeight().doubleValue() : 0;
                double itemWidth = product.getWidth() != null ? product.getWidth().doubleValue() : 0;
                double itemLength = product.getLength() != null ? product.getLength().doubleValue() : 0;

                if (itemWeight <= 0 || itemHeight <= 0 || itemWidth <= 0 || itemLength <= 0)
                    continue;

                for (int unitIndex = 0; unitIndex < quantity; unitIndex++) {
                    Map<String, Object> volume = new HashMap<>();
                    volume.put("weight", Math.max(itemWeight / 1000.0, 0.1));
                    volume.put("height", Math.max(itemHeight, 2));
                    volume.put("width", Math.max(itemWidth, 11));
                    volume.put("length", Math.max(itemLength, 16));
                    volumes.add(volume);
                }
                hasValidVolume = true;
            } catch (IllegalArgumentException exception) {
                log.warn("ProductId inválido no item do pedido: {}", item.getProductId());
            }
        }

        if (!hasValidVolume || volumes.isEmpty()) {
            throw new IllegalStateException(
                    "Não foi possível calcular as dimensões e peso do pedido. "
                            + "Verifique se os produtos estão cadastrados com peso, altura, largura e comprimento.");
        }

        return volumes;
    }

    /**
     * Builds the options section (insurance, receipt, own_hand, tags, invoice/DCE).
     */
    public static Map<String, Object> buildOptions(Order order, Map<String, Object> seller,
            BigDecimal insuranceValue) {
        Map<String, Object> options = new HashMap<>();
        options.put("insurance_value", insuranceValue.doubleValue());
        options.put("receipt", false);
        options.put("own_hand", false);
        options.put("reverse", false);
        options.put("platform", "Ateliê Filhos de Aruanda");
        options.put("reminder", "Pedido " + order.getOrderNumber());

        Map<String, Object> tagMap = new HashMap<>();
        tagMap.put("tag", order.getOrderNumber() != null ? order.getOrderNumber() : order.getId());
        tagMap.put("url", null);
        options.put("tags", List.of(tagMap));

        String shippingModel = (String) seller.getOrDefault("shippingModel", "DCE");
        if ("NFE".equalsIgnoreCase(shippingModel)) {
            String invoiceKey = (String) seller.get("invoiceKey");
            if (invoiceKey != null && !invoiceKey.isBlank()) {
                options.put("invoice", Map.of("key", invoiceKey));
            }
        } else if ("DCE".equalsIgnoreCase(shippingModel)) {
            String dceKey = (String) seller.get("dceKey");
            if (dceKey != null && !dceKey.isBlank()) {
                options.put("dce", Map.of("key", dceKey));
            }
        }

        return options;
    }
}

package com.atelie.ecommerce.application.dto.order;

import com.atelie.ecommerce.domain.order.model.OrderStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@JsonTest
class OrderDtoTest {

    @Autowired
    private JacksonTester<OrderResponse> responseTester;

    @Autowired
    private JacksonTester<CreateOrderRequest> requestTester;

    @Test
    @DisplayName("OrderResponse: Serialization of record works")
    void orderResponse_Serialization() throws Exception {
        OrderResponse response = new OrderResponse(
                UUID.randomUUID(),
                OrderStatus.PAID,
                "SITE",
                "EXT-123",
                "Customer",
                new BigDecimal("100.00"),
                new BigDecimal("15.00"),
                "Address",
                "Provider",
                "Service",
                "PIX",
                "approved",
                BigDecimal.ZERO,
                OffsetDateTime.now(),
                List.of(),
                null, null, null, null, null, null, null,
                "cust@test.com", "123456789", "11999999999", 1
        );

        var json = responseTester.write(response);

        assertThat(json).hasJsonPathStringValue("@.status", "PAID");
        assertThat(json).hasJsonPathNumberValue("@.totalAmount", 100.00);
        assertThat(json).hasJsonPathStringValue("@.customerEmail", "cust@test.com");
    }

    @Test
    @DisplayName("CreateOrderRequest: Deserialization of record works")
    void createOrderRequest_Deserialization() throws Exception {
        UUID productId = UUID.randomUUID();
        String json = """
                {
                    "source": "SITE",
                    "externalId": "EXT-456",
                    "customerName": "John Doe",
                    "customerEmail": "john@example.com",
                    "items": [
                        {
                            "productId": "%s",
                            "quantity": 2
                        }
                    ],
                    "shippingZipCode": "12345-678",
                    "paymentMethod": "CREDIT_CARD",
                    "installments": 3
                }
                """.formatted(productId);

        var request = requestTester.parse(json).getObject();

        assertThat(request.source()).isEqualTo("SITE");
        assertThat(request.customerEmail()).isEqualTo("john@example.com");
        assertThat(request.items().get(0).productId()).isEqualTo(productId);
        assertThat(request.items().get(0).quantity()).isEqualTo(2);
        assertThat(request.installments()).isEqualTo(3);
    }
}

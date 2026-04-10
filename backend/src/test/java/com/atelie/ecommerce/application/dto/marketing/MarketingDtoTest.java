package com.atelie.ecommerce.application.dto.marketing;

import com.atelie.ecommerce.domain.marketing.model.Coupon;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@JsonTest
class MarketingDtoTest {

    @Autowired
    private JacksonTester<Coupon> couponTester;

    @Autowired
    private JacksonTester<CouponValidateRequest> validateRequestTester;

    @Test
    @DisplayName("Coupon: Serialization of domain model used as DTO")
    void coupon_Serialization() throws Exception {
        Coupon coupon = Coupon.builder()
                .id(UUID.randomUUID())
                .code("WELCOME2026")
                .type(Coupon.CouponType.PERCENTAGE)
                .value(new BigDecimal("10.00"))
                .active(true)
                .build();

        var json = couponTester.write(coupon);

        assertThat(json).hasJsonPathStringValue("@.code", "WELCOME2026");
        assertThat(json).hasJsonPathStringValue("@.type", "PERCENTAGE");
        assertThat(json).hasJsonPathNumberValue("@.value", 10.00);
    }

    @Test
    @DisplayName("CouponValidateRequest: Deserialization of record works")
    void couponValidateRequest_Deserialization() throws Exception {
        UUID userId = UUID.randomUUID();
        String json = """
                {
                    "code": "CUPOM10",
                    "userId": "%s",
                    "cartTotal": 150.50,
                    "productIds": ["prod-1", "prod-2"]
                }
                """.formatted(userId);

        var request = validateRequestTester.parse(json).getObject();

        assertThat(request.code()).isEqualTo("CUPOM10");
        assertThat(request.userId()).isEqualTo(userId);
        assertThat(request.cartTotal()).isEqualTo(new BigDecimal("150.50"));
        assertThat(request.productIds()).containsExactly("prod-1", "prod-2");
    }
}

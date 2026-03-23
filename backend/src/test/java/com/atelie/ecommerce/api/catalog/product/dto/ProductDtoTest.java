package com.atelie.ecommerce.api.catalog.product.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;

import java.util.UUID;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@JsonTest
class ProductDtoTest {

    @Autowired
    private JacksonTester<ProductResponse> responseTester;

    @Autowired
    private JacksonTester<CreateProductRequest> requestTester;

    @Test
    @DisplayName("ProductResponse: Mapping JsonProperty correctly")
    void productResponse_Serialization() throws Exception {
        UUID categoryId = UUID.randomUUID();
        ProductResponse response = ProductResponse.builder()
                .id(UUID.randomUUID())
                .name("Test Product")
                .stockQuantity(50)
                .categoryId(categoryId)
                .discountPercentage(10)
                .build();

        var json = responseTester.write(response);

        assertThat(json).hasJsonPathStringValue("@.title", "Test Product");
        assertThat(json).hasJsonPathNumberValue("@.stock", 50);
        assertThat(json).hasJsonPathStringValue("@.category", categoryId.toString());
        assertThat(json).hasJsonPathNumberValue("@.discountPercentage", 10);
    }

    @Test
    @DisplayName("CreateProductRequest: Deserialization works with JsonProperty")
    void createProductRequest_Deserialization() throws Exception {
        UUID categoryId = UUID.randomUUID();
        String json = """
                {
                    "category": "%s",
                    "active": true,
                    "variants": [
                        {
                            "title": "Variant 1",
                            "sku": "SKU-DTO-1",
                            "price": 100.0,
                            "stock": 10
                        }
                    ]
                }
                """.formatted(categoryId);

        var request = requestTester.parse(json).getObject();

        assertThat(request.getCategoryId()).isEqualTo(categoryId);
        assertThat(request.getActive()).isTrue();
        assertThat(request.getVariants().get(0).getName()).isEqualTo("Variant 1");
        assertThat(request.getVariants().get(0).getStock()).isEqualTo(10);
    }
}

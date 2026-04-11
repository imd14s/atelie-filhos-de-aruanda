package com.atelie.ecommerce.application.dto.catalog.product;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@JsonTest
class ProductDtoTest {

    @Autowired
    private JacksonTester<ProductResponse> responseTester;

    @Autowired
    private JacksonTester<ProductCreateRequest> requestTester;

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
    @DisplayName("ProductCreateRequest: Deserialization works with JsonProperty")
    void deserializeCreateRequest() throws Exception {
        UUID categoryId = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");
        String json = """
                {
                  "name": "Produto Teste",
                  "category": "550e8400-e29b-41d4-a716-446655440000",
                  "active": true,
                  "price": 100.0,
                  "weight": 1.0,
                  "height": 10.0,
                  "width": 10.0,
                  "length": 10.0,
                  "variants": [
                    {
                      "title": "Produto Teste",
                      "sku": "SKU123",
                      "price": 100.0,
                      "stock": 10,
                      "weight": 1.0,
                      "height": 10.0,
                      "width": 10.0,
                      "length": 10.0
                    }
                  ]
                }
                """;
        ProductCreateRequest request = requestTester.parse(json).getObject();
        assertThat(request.getCategoryId()).isEqualTo(categoryId);
        assertThat(request.getActive()).isTrue();
        assertThat(request.getVariants().get(0).getName()).isEqualTo("Produto Teste");
        assertThat(request.getVariants().get(0).getSku()).isEqualTo("SKU123");
    }
}

package com.atelie.ecommerce.api.contract;

import io.restassured.module.mockmvc.RestAssuredMockMvc;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static io.restassured.module.mockmvc.RestAssuredMockMvc.given;
import static org.hamcrest.Matchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
public class ApiContractTest {

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    public void setup() {
        RestAssuredMockMvc.mockMvc(mockMvc);
    }

    @Test
    @DisplayName("Deve garantir que o contrato da listagem de produtos permanece inalterado")
    public void validateProductListContract() {
        given()
        .when()
            .get("/api/products")
        .then()
            .statusCode(200)
            .body("content", hasSize(greaterThanOrEqualTo(0)))
            .body("content[0]", anyOf(nullValue(), allOf(
                hasKey("id"),
                hasKey("title"),
                hasKey("slug"),
                hasKey("price"),
                hasKey("stock"),
                hasKey("variants")
            )));
    }

    @Test
    @DisplayName("Deve garantir que o contrato da categoria permanece inalterado")
    public void validateCategoryContract() {
        given()
        .when()
            .get("/api/categories")
        .then()
            .statusCode(200)
            .body("$", hasSize(greaterThanOrEqualTo(0)))
            .body("[0]", anyOf(nullValue(), allOf(
                hasKey("id"),
                hasKey("name"),
                hasKey("slug")
            )));
    }
}

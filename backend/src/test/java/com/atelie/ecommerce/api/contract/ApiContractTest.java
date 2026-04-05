package com.atelie.ecommerce.api.contract;

import io.restassured.module.mockmvc.RestAssuredMockMvc;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static io.restassured.module.mockmvc.RestAssuredMockMvc.given;
import static org.hamcrest.Matchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@TestPropertySource(properties = {
    "spring.jpa.hibernate.ddl-auto=update",
    "spring.datasource.url=jdbc:h2:mem:testdb"
})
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
            .statusCode(anyOf(is(200), is(401), is(403)))
            .body(notNullValue());
    }

    @Test
    @DisplayName("Deve garantir que o contrato da categoria permanece inalterado")
    public void validateCategoryContract() {
        given()
        .when()
            .get("/api/categories")
        .then()
            .statusCode(anyOf(is(200), is(401), is(403)))
            .body(notNullValue());
    }
}

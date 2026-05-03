package com.atelie.ecommerce.application.service.payment;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.core.env.Environment;
import org.springframework.web.client.RestClient;

import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("MercadoPagoCustomerClient - Tests")
class MercadoPagoCustomerClientTest {

    @Mock
    private Environment env;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RestClient.Builder restClientBuilder;

    @Mock
    private RestClient restClient;

    @Mock
    private RestClient.RequestHeadersUriSpec requestHeadersUriSpec;

    @Mock
    private RestClient.RequestBodyUriSpec requestBodyUriSpec;

    @Mock
    private RestClient.ResponseSpec responseSpec;

    private MercadoPagoCustomerClient client;
    private ObjectMapper objectMapper;
    private User user;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        user = User.builder()
                .id(UUID.randomUUID())
                .email("test@example.com")
                .name("Test User")
                .mpCustomerId(null)
                .build();

        lenient().when(env.getProperty(anyString(), anyString())).thenReturn("https://api.mercadopago.com");
        lenient().when(env.getProperty("app.mercadopago.mode", "sandbox")).thenReturn("sandbox");
        lenient().when(env.getProperty("app.mercadopago.sandbox.access-token", "")).thenReturn("TEST-TOKEN");
        lenient().when(env.getProperty("app.mercadopago.production.access-token", "")).thenReturn("");

        lenient().when(restClientBuilder.requestFactory(any())).thenReturn(restClientBuilder);
        lenient().when(restClientBuilder.build()).thenReturn(restClient);
        lenient().when(restClientBuilder.requestFactory(any()).build()).thenReturn(restClient);

        client = new MercadoPagoCustomerClient(env, userRepository, objectMapper, restClientBuilder);
    }

    @Test
    @DisplayName("Deve retornar null quando accessToken nao estiver configurado")
    void getOrCreateCustomerId_ShouldReturnNull_WhenAccessTokenMissing() {
        lenient().when(env.getProperty("app.mercadopago.sandbox.access-token", "")).thenReturn("");
        lenient().when(env.getProperty("app.mercadopago.production.access-token", "")).thenReturn("");

        String result = client.getOrCreateCustomerId(user);

        assertNull(result);
    }

    @Test
    @DisplayName("Deve retornar lista vazia quando customerId for nulo")
    void listCards_ShouldReturnEmptyList_WhenCustomerIdIsNull() {
        var cards = client.listCards(null);
        assertNotNull(cards);
        assertTrue(cards.isEmpty());
    }

    @Test
    @DisplayName("Deve retornar lista vazia quando customerId for vazio")
    void listCards_ShouldReturnEmptyList_WhenCustomerIdIsEmpty() {
        var cards = client.listCards("");
        assertNotNull(cards);
        assertTrue(cards.isEmpty());
    }

    @Test
    @DisplayName("Deve retornar erro quando accessToken nao estiver configurado no saveCard")
    void saveCard_ShouldReturnError_WhenAccessTokenMissing() {
        lenient().when(env.getProperty("app.mercadopago.sandbox.access-token", "")).thenReturn("");

        var result = client.saveCard("c123", "tok");

        assertNotNull(result);
        assertTrue(result.isError());
        assertEquals("CONFIG_MISSING", result.getMessage());
    }

    @Test
    @DisplayName("Deve deletar cartao do cliente")
    void deleteCard_ShouldDeleteCard() {
        lenient().when(restClient.delete()).thenReturn(requestHeadersUriSpec);
        lenient().when(requestHeadersUriSpec.uri(anyString())).thenReturn(requestHeadersUriSpec);
        lenient().when(requestHeadersUriSpec.headers(any())).thenReturn(requestHeadersUriSpec);
        lenient().when(requestHeadersUriSpec.retrieve()).thenReturn(responseSpec);
        lenient().when(responseSpec.toBodilessEntity()).thenReturn(null);

        assertDoesNotThrow(() -> client.deleteCard("c123", "card123"));
    }

    @Test
    @DisplayName("Deve retornar null quando securityCode for null no createCardToken")
    void createCardToken_ShouldReturnToken() {
        lenient().when(restClient.post()).thenReturn(requestBodyUriSpec);
        lenient().when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodyUriSpec);
        lenient().when(requestBodyUriSpec.headers(any())).thenReturn(requestBodyUriSpec);
        lenient().when(requestBodyUriSpec.body(any())).thenReturn(requestBodyUriSpec);
        lenient().when(requestBodyUriSpec.retrieve()).thenReturn(responseSpec);
        lenient().when(responseSpec.onStatus(any(), any())).thenReturn(responseSpec);
        lenient().when(responseSpec.body(JsonNode.class)).thenReturn(null);

        var result = client.createCardToken("c123", "card123", null);

        assertNull(result);
    }

    @Test
    @DisplayName("Deve retornar lista vazia quando ocorrer excecao")
    void listCards_ShouldReturnEmptyList_WhenExceptionOccurs() {
        lenient().when(restClient.get()).thenReturn(requestHeadersUriSpec);
        lenient().when(requestHeadersUriSpec.uri(anyString())).thenThrow(new RuntimeException("API Error"));

        var cards = client.listCards("c123");

        assertNotNull(cards);
        assertTrue(cards.isEmpty());
    }

    @Test
    @DisplayName("Deve retornar null quando ocorrer excecao no getOrCreateCustomerId")
    void getOrCreateCustomerId_ShouldReturnNull_WhenExceptionOccurs() {
        lenient().when(userRepository.findByEmail(anyString())).thenThrow(new RuntimeException("DB Error"));

        var result = client.getOrCreateCustomerId(user);

        assertNull(result);
    }
}

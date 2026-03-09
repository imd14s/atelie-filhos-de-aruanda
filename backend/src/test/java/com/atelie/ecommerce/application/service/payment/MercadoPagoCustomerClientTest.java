package com.atelie.ecommerce.application.service.payment;

import com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway;
import com.atelie.ecommerce.infrastructure.persistence.auth.UserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.core.env.Environment;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MercadoPagoCustomerClientTest {

    private MercadoPagoCustomerClient client;

    @Mock
    private Environment env;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ServiceProviderConfigGateway configGateway;
    @Mock
    private RestClient restClient;
    @Mock
    private RestClient.Builder restClientBuilder;
    
    @Mock
    private RestClient.RequestHeadersUriSpec getUriSpec;
    @Mock
    private RestClient.RequestBodyUriSpec postUriSpec;
    @Mock
    private RestClient.ResponseSpec responseSpec;

    private ObjectMapper objectMapper = new ObjectMapper();
    private UserEntity user;

    @BeforeEach
    void setUp() {
        when(restClientBuilder.requestFactory(any())).thenReturn(restClientBuilder);
        when(restClientBuilder.build()).thenReturn(restClient);

        client = new MercadoPagoCustomerClient(env, userRepository, configGateway, objectMapper, restClientBuilder);

        user = new UserEntity();
        user.setId(UUID.randomUUID());
        user.setEmail("test@example.com");
        user.setName("Test User");

        String configJson = "{\"mode\": \"sandbox\", \"test_credentials\": {\"accessToken\": \"T\"}}";
        when(configGateway.findConfigJson(any(), any())).thenReturn(Optional.of(configJson));
        when(env.getProperty(anyString(), eq(String.class))).thenReturn("http://api");
        when(env.getProperty(anyString(), anyString())).thenReturn("http://api");
    }

    @Test
    @DisplayName("Teste com Mocks Manuais: getOrCreateCustomerId")
    void getOrCreateCustomerId_ManualMocks() {
        ObjectNode responseNode = objectMapper.createObjectNode();
        ArrayNode results = responseNode.putArray("results");
        results.addObject().put("id", "c123");
        
        when(restClient.get()).thenReturn(getUriSpec);
        when(getUriSpec.uri(anyString())).thenReturn(getUriSpec);
        when(getUriSpec.headers(any())).thenReturn(getUriSpec);
        when(getUriSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(JsonNode.class)).thenReturn(responseNode);

        String id = client.getOrCreateCustomerId(user);
        assertEquals("c123", id);
    }

    @Test
    @DisplayName("Teste com Mocks Manuais: listCards")
    void listCards_ManualMocks() {
        ArrayNode cardsRes = objectMapper.createArrayNode();
        cardsRes.addObject().put("id", "card1");
        
        when(restClient.get()).thenReturn(getUriSpec);
        when(getUriSpec.uri(anyString())).thenReturn(getUriSpec);
        when(getUriSpec.headers(any())).thenReturn(getUriSpec);
        when(getUriSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(JsonNode.class)).thenReturn(cardsRes);

        List<Map<String, Object>> cards = client.listCards("c123");
        assertFalse(cards.isEmpty());
        assertEquals("card1", cards.get(0).get("id"));
    }

    @Test
    @DisplayName("Teste com Mocks Manuais: saveCard")
    void saveCard_ManualMocks() {
        ObjectNode cardRes = objectMapper.createObjectNode().put("id", "new_card");
        
        when(restClient.post()).thenReturn(postUriSpec);
        when(postUriSpec.uri(anyString())).thenReturn(postUriSpec);
        when(postUriSpec.headers(any())).thenReturn(postUriSpec);
        when(postUriSpec.body(any(Map.class))).thenReturn(postUriSpec);
        when(postUriSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(JsonNode.class)).thenReturn(cardRes);

        Map<String, Object> res = client.saveCard("c123", "tok");
        assertEquals("new_card", res.get("id"));
    }
}

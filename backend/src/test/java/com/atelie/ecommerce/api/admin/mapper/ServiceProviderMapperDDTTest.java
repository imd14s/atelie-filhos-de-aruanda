package com.atelie.ecommerce.api.admin.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mapstruct.factory.Mappers;

import com.atelie.ecommerce.application.dto.admin.ServiceProviderResponse;
import com.atelie.ecommerce.domain.service.model.ServiceProvider;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Data-Driven Tests for ServiceProviderMapper.
 *
 * <p>Cobre a regressão "PATCH /admin/providers/null" causada por desalinhamento
 * de nomes entre o domínio ({@code providerId}) e o DTO ({@code identifier}).
 * Sem o {@code @Mapping} explícito, o MapStruct deixava o id null em silêncio,
 * quebrando todo endpoint que retorna {@link ServiceProviderResponse}.
 */
class ServiceProviderMapperDDTTest {

    private final ServiceProviderMapper mapper = Mappers.getMapper(ServiceProviderMapper.class);

    @Nested
    @DisplayName("toResponse - Field Mapping")
    class FieldMapping {

        @Test
        @DisplayName("[CF] providerId do domínio é mapeado para identifier do DTO")
        void toResponse_shouldMapProviderIdToIdentifier() {
            UUID expectedId = UUID.randomUUID();
            ServiceProvider domain = ServiceProvider.builder()
                    .providerId(expectedId)
                    .serviceType(ServiceType.SHIPPING)
                    .code("MELHOR_ENVIO")
                    .name("Melhor Envio")
                    .driverKey("shipping.melhorenvio")
                    .enabled(true)
                    .priority(1)
                    .healthEnabled(true)
                    .build();

            ServiceProviderResponse response = mapper.toResponse(domain);

            assertNotNull(response);
            assertEquals(expectedId, response.getIdentifier(),
                    "identifier deve receber o valor de providerId do domínio");
        }

        @Test
        @DisplayName("[CF] Todos os campos escalares são mapeados")
        void toResponse_shouldMapAllScalarFields() {
            UUID providerId = UUID.randomUUID();
            ServiceProvider domain = ServiceProvider.builder()
                    .providerId(providerId)
                    .serviceType(ServiceType.PAYMENT)
                    .code("MERCADO_PAGO")
                    .name("Mercado Pago")
                    .driverKey("payment.mercadopago")
                    .enabled(false)
                    .priority(5)
                    .healthEnabled(true)
                    .build();

            ServiceProviderResponse response = mapper.toResponse(domain);

            assertEquals(providerId, response.getIdentifier());
            assertEquals(ServiceType.PAYMENT, response.getServiceType());
            assertEquals("MERCADO_PAGO", response.getCode());
            assertEquals("Mercado Pago", response.getName());
            assertEquals("payment.mercadopago", response.getDriverKey());
            assertEquals(false, response.isEnabled());
            assertEquals(5, response.getPriority());
            assertEquals(true, response.isHealthEnabled());
        }

        @ParameterizedTest(name = "[CF] {0} provider preserva o id")
        @MethodSource("provideServiceTypeScenarios")
        @DisplayName("[CF] Mapping funciona para todos os ServiceType")
        void toResponse_shouldPreserveIdAcrossServiceTypes(String label, ServiceType serviceType) {
            UUID providerId = UUID.randomUUID();
            ServiceProvider domain = ServiceProvider.builder()
                    .providerId(providerId)
                    .serviceType(serviceType)
                    .code("CODE")
                    .name(label)
                    .enabled(true)
                    .priority(0)
                    .healthEnabled(true)
                    .build();

            ServiceProviderResponse response = mapper.toResponse(domain);

            assertEquals(providerId, response.getIdentifier(),
                    "id deve ser populado independente do serviceType — afeta toggle de qualquer provedor");
            assertEquals(serviceType, response.getServiceType());
        }

        private static Stream<Arguments> provideServiceTypeScenarios() {
            return Stream.of(
                    Arguments.of("SHIPPING", ServiceType.SHIPPING),
                    Arguments.of("PAYMENT", ServiceType.PAYMENT),
                    Arguments.of("MARKETPLACE", ServiceType.MARKETPLACE));
        }
    }

    @Nested
    @DisplayName("toResponse - Boundary")
    class Boundary {

        @Test
        @DisplayName("[BC] Domain null retorna null")
        void toResponse_shouldReturnNullForNullDomain() {
            assertNull(mapper.toResponse(null));
        }

        @Test
        @DisplayName("[BC] providerId nulo no domínio resulta em identifier nulo")
        void toResponse_shouldPropagateNullProviderId() {
            ServiceProvider domain = ServiceProvider.builder()
                    .providerId(null)
                    .serviceType(ServiceType.SHIPPING)
                    .code("CODE")
                    .name("Sem ID")
                    .enabled(true)
                    .priority(0)
                    .healthEnabled(true)
                    .build();

            ServiceProviderResponse response = mapper.toResponse(domain);

            assertNotNull(response);
            assertNull(response.getIdentifier(),
                    "providerId null deve propagar null sem mascarar com outro valor");
        }
    }

    @Nested
    @DisplayName("toResponse - JSON Contract")
    class JsonContract {

        @Test
        @DisplayName("[CF] DTO serializa 'identifier' como JSON \"id\" via @JsonProperty")
        void toResponse_shouldSerializeIdentifierAsIdInJson() throws Exception {
            UUID providerId = UUID.randomUUID();
            ServiceProvider domain = ServiceProvider.builder()
                    .providerId(providerId)
                    .serviceType(ServiceType.SHIPPING)
                    .code("J3_FLEX")
                    .name("J3 Flex")
                    .driverKey("shipping.j3flex")
                    .enabled(true)
                    .priority(2)
                    .healthEnabled(true)
                    .build();

            ServiceProviderResponse response = mapper.toResponse(domain);
            String json = new ObjectMapper().writeValueAsString(response);

            assertTrue(json.contains("\"id\":\"" + providerId + "\""),
                    "JSON deve conter \"id\":<uuid> — contrato consumido pelo frontend");
            assertTrue(!json.contains("\"identifier\""),
                    "Nome interno 'identifier' não deve vazar no JSON");
        }
    }
}

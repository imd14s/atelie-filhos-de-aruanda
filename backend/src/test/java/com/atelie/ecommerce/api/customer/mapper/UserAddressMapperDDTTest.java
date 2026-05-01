package com.atelie.ecommerce.api.customer.mapper;

import static org.junit.jupiter.api.Assertions.*;

import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.atelie.ecommerce.application.dto.customer.UserAddressRequest;
import com.atelie.ecommerce.application.dto.customer.UserAddressResponse;
import com.atelie.ecommerce.domain.customer.model.UserAddress;

@SpringBootTest(classes = com.atelie.ecommerce.EcommerceApplication.class)
class UserAddressMapperDDTTest {

    @Autowired
    private UserAddressMapper mapper;

    @Nested
    @DisplayName("UserAddressMapper - toDomain Tests")
    class ToDomainTests {

        @Test
        void toDomain_NullRequest_ReturnsNull() {
            UserAddress result = mapper.toDomain(null);
            assertNull(result);
        }

        @Test
        void toDomain_CompleteRequest_MapsAllFields() {
            UserAddressRequest request = UserAddressRequest.builder()
                    .street("Rua das Flores")
                    .number("123")
                    .complement("Apto 45")
                    .neighborhood("Jardim Primavera")
                    .city("São Paulo")
                    .state("SP")
                    .zipCode("01234-567")
                    .isDefault(true)
                    .build();

            UserAddress result = mapper.toDomain(request);

            assertNotNull(result);
            assertEquals("Rua das Flores", result.getStreet());
            assertEquals("123", result.getNumber());
            assertEquals("Apto 45", result.getComplement());
            assertEquals("Jardim Primavera", result.getNeighborhood());
            assertEquals("São Paulo", result.getCity());
            assertEquals("SP", result.getState());
            assertEquals("01234-567", result.getZipCode());
            assertTrue(result.getIsDefault());
        }

        @Test
        void toDomain_RequestWithoutOptionalFields_MapsRequired() {
            UserAddressRequest request = UserAddressRequest.builder()
                    .street("Av. Principal")
                    .number("500")
                    .neighborhood("Centro")
                    .city("Campinas")
                    .state("SP")
                    .zipCode("13000-000")
                    .build();

            UserAddress result = mapper.toDomain(request);

            assertNotNull(result);
            assertEquals("Av. Principal", result.getStreet());
            assertEquals("500", result.getNumber());
            assertEquals("Centro", result.getNeighborhood());
            assertEquals("Campinas", result.getCity());
            assertEquals("SP", result.getState());
            assertEquals("13000-000", result.getZipCode());
            assertNull(result.getComplement());
            assertFalse(result.getIsDefault());
        }

        @Test
        void toDomain_NullComplement_MapsAsNull() {
            UserAddressRequest request = UserAddressRequest.builder()
                    .street("Test Street")
                    .number("1")
                    .complement(null)
                    .neighborhood("Test")
                    .city("Test")
                    .state("TS")
                    .zipCode("00000-000")
                    .build();

            UserAddress result = mapper.toDomain(request);

            assertNotNull(result);
            assertNull(result.getComplement());
        }

        @ParameterizedTest
        @MethodSource("provideRequestScenarios")
        void toDomain_MappingScenarios(String description, UserAddressRequest request) {
            UserAddress result = mapper.toDomain(request);

            if (request == null) {
                assertNull(result);
            } else {
                assertNotNull(result);
                assertEquals(request.getStreet(), result.getStreet());
                assertEquals(request.getNumber(), result.getNumber());
            }
        }

        static Stream<Object[]> provideRequestScenarios() {
            return Stream.of(
                    new Object[]{"T01: [CF] Null request", null},
                    new Object[]{"T02: [CF] Request with all fields", UserAddressRequest.builder()
                            .street("Full Street")
                            .number("999")
                            .complement("Suite")
                            .neighborhood("Full Neighborhood")
                            .city("Full City")
                            .state("FS")
                            .zipCode("99999-999")
                            .isDefault(true)
                            .build()},
                    new Object[]{"T03: [BC] Minimal request", UserAddressRequest.builder()
                            .street("Min St")
                            .number("1")
                            .neighborhood("Min")
                            .city("Min")
                            .state("MN")
                            .zipCode("00000-000")
                            .build()}
            );
        }
    }

    @Nested
    @DisplayName("UserAddressMapper - toResponse Tests")
    class ToResponseTests {

        @Test
        void toResponse_NullDomain_ReturnsNull() {
            UserAddressResponse result = mapper.toResponse(null);
            assertNull(result);
        }

        @Test
        void toResponse_CompleteDomain_MapsAllFields() {
            UserAddress domain = UserAddress.builder()
                    .id(UUID.randomUUID())
                    .userId(UUID.randomUUID())
                    .street("Rua Teste")
                    .number("456")
                    .complement("Bloco B")
                    .neighborhood("Vila Nova")
                    .city("Rio de Janeiro")
                    .state("RJ")
                    .zipCode("20000-000")
                    .isDefault(false)
                    .build();

            UserAddressResponse result = mapper.toResponse(domain);

            assertNotNull(result);
            assertEquals(domain.getId(), result.getId());
            assertEquals("Rua Teste", result.getStreet());
            assertEquals("456", result.getNumber());
            assertEquals("Bloco B", result.getComplement());
            assertEquals("Vila Nova", result.getNeighborhood());
            assertEquals("Rio de Janeiro", result.getCity());
            assertEquals("RJ", result.getState());
            assertEquals("20000-000", result.getZipCode());
            assertFalse(result.getIsDefault());
        }

        @Test
        void toResponse_DomainWithoutOptionalFields_MapsRequired() {
            UserAddress domain = UserAddress.builder()
                    .id(UUID.randomUUID())
                    .street("Simple Street")
                    .number("10")
                    .neighborhood("Simple")
                    .city("Simple")
                    .state("SS")
                    .zipCode("11111-111")
                    .build();

            UserAddressResponse result = mapper.toResponse(domain);

            assertNotNull(result);
            assertEquals("Simple Street", result.getStreet());
            assertEquals("10", result.getNumber());
            assertEquals("Simple", result.getNeighborhood());
            assertEquals("Simple", result.getCity());
            assertEquals("SS", result.getState());
            assertEquals("11111-111", result.getZipCode());
            assertNull(result.getComplement());
            assertFalse(result.getIsDefault());
        }

        @Test
        void toResponse_MapsIdCorrectly() {
            UUID addressId = UUID.randomUUID();
            UserAddress domain = UserAddress.builder()
                    .id(addressId)
                    .street("ID Test")
                    .number("1")
                    .neighborhood("Test")
                    .city("Test")
                    .state("TS")
                    .zipCode("00000-000")
                    .build();

            UserAddressResponse result = mapper.toResponse(domain);

            assertNotNull(result);
            assertEquals(addressId, result.getId());
        }

        @ParameterizedTest
        @MethodSource("provideDomainScenarios")
        void toResponse_MappingScenarios(String description, UserAddress domain) {
            UserAddressResponse result = mapper.toResponse(domain);

            if (domain == null) {
                assertNull(result);
            } else {
                assertNotNull(result);
            }
        }

        static Stream<Object[]> provideDomainScenarios() {
            return Stream.of(
                    new Object[]{"T01: [CF] Null domain", null},
                    new Object[]{"T02: [CF] Domain with all fields", UserAddress.builder()
                            .id(UUID.randomUUID())
                            .userId(UUID.randomUUID())
                            .street("Complete Street")
                            .number("888")
                            .complement("Complete Complement")
                            .neighborhood("Complete Neighborhood")
                            .city("Complete City")
                            .state("CC")
                            .zipCode("88888-888")
                            .isDefault(true)
                            .build()},
                    new Object[]{"T03: [BC] Minimal domain", UserAddress.builder()
                            .id(UUID.randomUUID())
                            .street("Min St")
                            .number("1")
                            .neighborhood("Min")
                            .city("Min")
                            .state("MN")
                            .zipCode("00000-000")
                            .build()}
            );
        }
    }

    @Nested
    @DisplayName("UserAddressMapper - Integration Tests")
    class IntegrationTests {

        @Test
        void roundTrip_RequestToDomainToResponse_MatchesOriginal() {
            UserAddressRequest originalRequest = UserAddressRequest.builder()
                    .street("Round Trip Street")
                    .number("777")
                    .complement("Unit 777")
                    .neighborhood("Round Trip")
                    .city("Round City")
                    .state("RT")
                    .zipCode("77777-777")
                    .isDefault(true)
                    .build();

            UserAddress domain = mapper.toDomain(originalRequest);
            UserAddressResponse response = mapper.toResponse(domain);

            assertNotNull(domain);
            assertNotNull(response);
            assertEquals(originalRequest.getStreet(), response.getStreet());
            assertEquals(originalRequest.getNumber(), response.getNumber());
            assertEquals(originalRequest.getComplement(), response.getComplement());
            assertEquals(originalRequest.getNeighborhood(), response.getNeighborhood());
            assertEquals(originalRequest.getCity(), response.getCity());
            assertEquals(originalRequest.getState(), response.getState());
            assertEquals(originalRequest.getZipCode(), response.getZipCode());
        }

        @Test
        void roundTrip_MinimalRequest_MatchesOriginal() {
            UserAddressRequest originalRequest = UserAddressRequest.builder()
                    .street("Min")
                    .number("1")
                    .neighborhood("M")
                    .city("M")
                    .state("MM")
                    .zipCode("00000-000")
                    .build();

            UserAddress domain = mapper.toDomain(originalRequest);
            UserAddressResponse response = mapper.toResponse(domain);

            assertNotNull(response);
            assertEquals(originalRequest.getStreet(), response.getStreet());
            assertEquals(originalRequest.getNumber(), response.getNumber());
        }
    }
}
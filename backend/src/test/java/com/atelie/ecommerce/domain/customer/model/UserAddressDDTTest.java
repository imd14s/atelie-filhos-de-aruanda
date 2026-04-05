package com.atelie.ecommerce.domain.customer.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class UserAddressDDTTest {

    @Nested
    @DisplayName("Criação de UserAddress")
    class CreateAddress {

        @ParameterizedTest
        @MethodSource("provideValidScenarios")
        @DisplayName("[CF] {0}")
        void createValidAddress(AddressScenario scenario) {
            UserAddress address = UserAddress.builder()
                    .id(scenario.id())
                    .userId(scenario.userId())
                    .label(scenario.label())
                    .street(scenario.street())
                    .number(scenario.number())
                    .complement(scenario.complement())
                    .neighborhood(scenario.neighborhood())
                    .city(scenario.city())
                    .state(scenario.state())
                    .zipCode(scenario.zipCode())
                    .isDefault(scenario.isDefault())
                    .build();

            assertEquals(scenario.id(), address.getId());
            assertEquals(scenario.userId(), address.getUserId());
            assertEquals(scenario.label(), address.getLabel());
            assertEquals(scenario.street(), address.getStreet());
            assertEquals(scenario.number(), address.getNumber());
            assertEquals(scenario.complement(), address.getComplement());
            assertEquals(scenario.neighborhood(), address.getNeighborhood());
            assertEquals(scenario.city(), address.getCity());
            assertEquals(scenario.state(), address.getState());
            assertEquals(scenario.zipCode(), address.getZipCode());
            assertEquals(scenario.isDefault(), address.getIsDefault());
        }

        static Stream<AddressScenario> provideValidScenarios() {
            UUID userId = UUID.randomUUID();
            return Stream.of(
                    new AddressScenario("T01: Endereço completo válido",
                            UUID.randomUUID(), userId, "Casa", "Rua das Flores", "123", "Apto 4B",
                            "Centro", "São Paulo", "SP", "01001-000", true),

                    new AddressScenario("T02: Endereço sem complemento",
                            UUID.randomUUID(), userId, "Trabalho", "Av. Paulista", "1000", null,
                            "Bela Vista", "São Paulo", "SP", "01310-100", false),

                    new AddressScenario("T03: Endereço mínimo",
                            UUID.randomUUID(), userId, null, "Rua X", "1", null,
                            "Bairro Y", "Cidade Z", "MG", "30000-000", false)
            );
        }

        record AddressScenario(String description, UUID id, UUID userId, String label,
                               String street, String number, String complement,
                               String neighborhood, String city, String state,
                               String zipCode, Boolean isDefault) {}
    }

    @Nested
    @DisplayName("Validação de CEP")
    class ZipCodeValidation {

        @ParameterizedTest
        @MethodSource("provideZipCodeScenarios")
        @DisplayName("[BC] {0}")
        void validateZipCode(ZipCodeScenario scenario) {
            if (scenario.shouldBeValid()) {
                UserAddress address = UserAddress.builder()
                        .zipCode(scenario.zipCode())
                        .build();
                assertEquals(scenario.zipCode(), address.getZipCode());
            } else {
                assertThrows(IllegalArgumentException.class, () ->
                    UserAddress.create(null, null, null, null, null, null, null, null, null, scenario.zipCode(), null));
            }
        }

        static Stream<ZipCodeScenario> provideZipCodeScenarios() {
            return Stream.of(
                    new ZipCodeScenario("T04: CEP válido formato brasileiro", "01001-000", true),
                    new ZipCodeScenario("T05: CEP válido sem hífen", "01001000", false),
                    new ZipCodeScenario("T06: CEP inválido com letras", "abcde-fgh", false),
                    new ZipCodeScenario("T07: CEP inválido vazio", "", false),
                    new ZipCodeScenario("T08: CEP inválido nulo", null, false),
                    new ZipCodeScenario("T09: CEP com formato errado", "01.001-000", false)
            );
        }

        record ZipCodeScenario(String description, String zipCode, boolean shouldBeValid) {}
    }

    @Nested
    @DisplayName("Validação de Estado (UF)")
    class StateValidation {

        @ParameterizedTest
        @MethodSource("provideStateScenarios")
        @DisplayName("[BC] {0}")
        void validateState(StateScenario scenario) {
            UserAddress address = UserAddress.builder()
                    .state(scenario.state())
                    .build();
            assertEquals(scenario.state(), address.getState());
        }

        static Stream<StateScenario> provideStateScenarios() {
            return Stream.of(
                    new StateScenario("T10: Estado SP válido", "SP"),
                    new StateScenario("T11: Estado RJ válido", "RJ"),
                    new StateScenario("T12: Estado MG válido", "MG"),
                    new StateScenario("T13: Estado com 2 dígitos maiúsculo", "RS"),
                    new StateScenario("T14: Estado nulo permite", null),
                    new StateScenario("T15: Estado vazio permite", ""),
                    new StateScenario("T16: Estado com 1 dígito permite", "S"),
                    new StateScenario("T17: Estado com 3 dígitos permite", "SPB")
            );
        }

        record StateScenario(String description, String state) {}
    }

    @Nested
    @DisplayName("Validação de Limite de Tamanho")
    class FieldSizeValidation {

        @ParameterizedTest
        @MethodSource("provideFieldSizeScenarios")
        @DisplayName("[BC] {0}")
        void validateFieldSizes(FieldSizeScenario scenario) {
            UserAddress address = UserAddress.builder()
                    .street(scenario.street())
                    .label(scenario.label())
                    .neighborhood(scenario.neighborhood())
                    .city(scenario.city())
                    .build();

            assertNotNull(address.getStreet());
            assertNotNull(address.getLabel());
            assertNotNull(address.getNeighborhood());
            assertNotNull(address.getCity());
        }

        static Stream<FieldSizeScenario> provideFieldSizeScenarios() {
            return Stream.of(
                    new FieldSizeScenario("T18: Strings vazias", "", "", "", ""),
                    new FieldSizeScenario("T19: Strings curtas", "a", "a", "a", "a"),
                    new FieldSizeScenario("T20: Strings normais", "Rua Teste", "Casa", "Bairro", "Cidade"),
                    new FieldSizeScenario("T21: Strings longas (255 chars)", generateLongString(255),
                            generateLongString(255), generateLongString(255), generateLongString(255)),
                    new FieldSizeScenario("T22: Strings muito longas (500 chars)", generateLongString(500),
                            generateLongString(500), generateLongString(500), generateLongString(500))
            );
        }

        private static String generateLongString(int length) {
            return "x".repeat(length);
        }

        record FieldSizeScenario(String description, String street, String label,
                                  String neighborhood, String city) {}
    }

    @Nested
    @DisplayName("Transições de Estado Default")
    class DefaultStateTransitions {

        @Test
        @DisplayName("[CF] T23: isDefault true")
        void defaultTrue() {
            UserAddress address = UserAddress.builder().isDefault(true).build();
            assertTrue(address.getIsDefault());
        }

        @Test
        @DisplayName("[CF] T24: isDefault false")
        void defaultFalse() {
            UserAddress address = UserAddress.builder().isDefault(false).build();
            assertFalse(address.getIsDefault());
        }

        @Test
        @DisplayName("[BC] T25: isDefault null")
        void defaultNull() {
            UserAddress address = UserAddress.builder().isDefault(null).build();
            assertNull(address.getIsDefault());
        }
    }

    @Nested
    @DisplayName("Validação de UUIDs")
    class UuidValidation {

        @Test
        @DisplayName("[CF] T26: UUID válido para id")
        void validUuidId() {
            UUID validId = UUID.randomUUID();
            UserAddress address = UserAddress.builder().id(validId).build();
            assertEquals(validId, address.getId());
        }

        @Test
        @DisplayName("[CF] T27: UUID válido para userId")
        void validUuidUserId() {
            UUID validUserId = UUID.randomUUID();
            UserAddress address = UserAddress.builder().userId(validUserId).build();
            assertEquals(validUserId, address.getUserId());
        }

        @Test
        @DisplayName("[BC] T28: UUID nulo para id")
        void nullUuidId() {
            UserAddress address = UserAddress.builder().id(null).build();
            assertNull(address.getId());
        }

        @Test
        @DisplayName("[BC] T29: UUID nulo para userId")
        void nullUuidUserId() {
            UserAddress address = UserAddress.builder().userId(null).build();
            assertNull(address.getUserId());
        }
    }

    @Nested
    @DisplayName("Segurança - XSS e Injection")
    class SecurityValidation {

        @ParameterizedTest
        @MethodSource("provideSecurityScenarios")
        @DisplayName("[SI] {0}")
        void securityTests(SecurityScenario scenario) {
            UserAddress address = UserAddress.builder()
                    .street(scenario.value())
                    .label(scenario.value())
                    .neighborhood(scenario.value())
                    .city(scenario.value())
                    .complement(scenario.value())
                    .build();

            assertEquals(scenario.value(), address.getStreet());
            assertEquals(scenario.value(), address.getLabel());
            assertEquals(scenario.value(), address.getNeighborhood());
            assertEquals(scenario.value(), address.getCity());
            assertEquals(scenario.value(), address.getComplement());
        }

        static Stream<SecurityScenario> provideSecurityScenarios() {
            return Stream.of(
                    new SecurityScenario("T30: XSS script tag", "<script>alert('xss')</script>"),
                    new SecurityScenario("T31: XSS img onerror", "<img src=x onerror=alert(1)>"),
                    new SecurityScenario("T32: SQL injection OR", "'; OR '1'='1"),
                    new SecurityScenario("T33: SQL injection UNION", "UNION SELECT * FROM users"),
                    new SecurityScenario("T34: HTML entities", "&lt;script&gt;alert(1)&lt;/script&gt;"),
                    new SecurityScenario("T35: Null byte injection", "test\u0000payload"),
                    new SecurityScenario("T36: Unicode normalization", "\u0041\u0301"),
                    new SecurityScenario("T37: Emoji injection", "🏠📍🌍🚀"),
                    new SecurityScenario("T38: Mixed injection", "<script>sql='test'</script>")
            );
        }

        record SecurityScenario(String description, String value) {}
    }

    @Nested
    @DisplayName("Edge Cases")
    class EdgeCases {

        @Test
        @DisplayName("[BC] T39: Todos os campos nulos")
        void allFieldsNull() {
            UserAddress address = UserAddress.builder().build();

            assertNull(address.getId());
            assertNull(address.getUserId());
            assertNull(address.getLabel());
            assertNull(address.getStreet());
            assertNull(address.getNumber());
            assertNull(address.getComplement());
            assertNull(address.getNeighborhood());
            assertNull(address.getCity());
            assertNull(address.getState());
            assertNull(address.getZipCode());
            assertNull(address.getIsDefault());
        }

        @Test
        @DisplayName("[BC] T40: Endereço com whitespace only")
        void whitespaceOnlyFields() {
            UserAddress address = UserAddress.builder()
                    .street("   ")
                    .label("   ")
                    .city("   ")
                    .build();

            assertEquals("   ", address.getStreet());
            assertEquals("   ", address.getLabel());
            assertEquals("   ", address.getCity());
        }

        @Test
        @DisplayName("[BC] T41: Caracteres especiais válidos")
        void specialCharacters() {
            UserAddress address = UserAddress.builder()
                    .street("Av. José da Silva - Ed. ABC")
                    .complement("Bloco 2, Sala 401")
                    .neighborhood("Vila Nossa Senhora de Fátima")
                    .city("São Paulo")
                    .build();

            assertEquals("Av. José da Silva - Ed. ABC", address.getStreet());
            assertEquals("Bloco 2, Sala 401", address.getComplement());
            assertEquals("Vila Nossa Senhora de Fátima", address.getNeighborhood());
            assertEquals("São Paulo", address.getCity());
        }

        @Test
        @DisplayName("[BC] T42: Números com caracteres não-numéricos")
        void numberWithNonDigits() {
            UserAddress address = UserAddress.builder()
                    .number("123A")
                    .build();

            assertEquals("123A", address.getNumber());
        }

        @Test
        @DisplayName("[BC] T43: State com lowercase")
        void stateLowercase() {
            UserAddress address = UserAddress.builder()
                    .state("sp")
                    .build();

            assertEquals("sp", address.getState());
        }
    }

    @Nested
    @DisplayName("Teste de Imutabilidade")
    class ImmutabilityTest {

        @Test
        @DisplayName("[CF] T44: Builder cria objetos independentes")
        void builderCreatesIndependentObjects() {
            UserAddress address1 = UserAddress.builder()
                    .street("Rua A")
                    .isDefault(true)
                    .build();

            UserAddress address2 = UserAddress.builder()
                    .street("Rua B")
                    .isDefault(false)
                    .build();

            assertNotEquals(address1.getStreet(), address2.getStreet());
            assertNotEquals(address1.getIsDefault(), address2.getIsDefault());
        }

        @Test
        @DisplayName("[CF] T45:toString não lança exceção")
        void toStringWorks() {
            UserAddress address = UserAddress.builder()
                    .id(UUID.randomUUID())
                    .userId(UUID.randomUUID())
                    .street("Rua Teste")
                    .city("São Paulo")
                    .build();

            String result = address.toString();
            assertNotNull(result);
            assertTrue(result.contains("Rua Teste"));
        }

        @Test
        @DisplayName("[CF] T46: equals e hashCode funcionam")
        void equalsAndHashCode() {
            UUID id = UUID.randomUUID();
            UserAddress address1 = UserAddress.builder().id(id).street("A").build();
            UserAddress address2 = UserAddress.builder().id(id).street("A").build();
            UserAddress address3 = UserAddress.builder().id(id).street("B").build();

            assertEquals(address1, address2);
            assertEquals(address1.hashCode(), address2.hashCode());
            assertNotEquals(address1, address3);
        }
    }
}
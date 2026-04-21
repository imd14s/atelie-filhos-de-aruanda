package com.atelie.ecommerce.infrastructure.service.admin;

import com.atelie.ecommerce.application.service.admin.AdminProviderService;
import com.atelie.ecommerce.application.dto.admin.ServiceProviderRequest;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.service.model.ServiceProvider;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.atelie.ecommerce.domain.service.port.ServiceProviderGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AdminProviderServiceDDTTest {

    @Mock
    private ServiceProviderGateway gateway;

    @InjectMocks
    private AdminProviderService service;

    private UUID providerId;

    @BeforeEach
    void setUp() {
        providerId = UUID.randomUUID();
    }

    private ServiceProvider createProvider(UUID id, String code, String name) {
        return ServiceProvider.builder()
                .id(id)
                .code(code)
                .name(name)
                .serviceType(ServiceType.PAYMENT)
                .enabled(true)
                .priority(1)
                .driverKey("TestDriver")
                .healthEnabled(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    private ServiceProvider createProvider(String code, String name) {
        return createProvider(UUID.randomUUID(), code, name);
    }

    @Nested
    @DisplayName("Criação de Provider")
    class CreateProvider {

        @ParameterizedTest
        @MethodSource("provideCreateScenarios")
        @DisplayName("[CF] {0}")
        void create_Scenarios(CreateScenario scenario) {
            if (scenario.existingCode() != null) {
                when(gateway.findByCode(scenario.code())).thenReturn(
                        Optional.of(createProvider(scenario.code(), "Existing")));
            } else {
                when(gateway.findByCode(scenario.code())).thenReturn(Optional.empty());
            }

            when(gateway.save(any(ServiceProvider.class))).thenAnswer(inv -> inv.getArgument(0));

            ServiceProviderRequest request = new ServiceProviderRequest(
                    scenario.name(), scenario.serviceType(), scenario.code(),
                    scenario.priority(), scenario.driverKey(),
                    scenario.healthEnabled(), scenario.enabled());

            ServiceProvider result = service.create(request);

            assertNotNull(result);
            // Quando provider existente, retorna o existente (não o novo nome)
            assertEquals(scenario.existingCode() != null ? "Existing" : scenario.name(), result.getName());
            assertEquals(scenario.code(), result.getCode());

            // Quando provider não existe, deve salvar. Quando existe, retorna o existente.
            if (scenario.existingCode() == null) {
                verify(gateway).save(any(ServiceProvider.class));
            } else {
                verify(gateway, never()).save(any());
            }
        }

        static Stream<CreateScenario> provideCreateScenarios() {
            return Stream.of(
                    new CreateScenario("T01: Criar provider MercadoPago",
                            "MercadoPago", ServiceType.PAYMENT, "MERCADO_PAGO",
                            1, "MercadoPagoDriver", true, true, null),

                    new CreateScenario("T02: Criar provider MELHOR_ENVIO",
                            "Melhor Envio", ServiceType.SHIPPING, "MELHOR_ENVIO",
                            1, "MelhorEnvioDriver", true, true, null),

                    new CreateScenario("T03: Criar provider com prioridade baixa",
                            "Provider Backup", ServiceType.PAYMENT, "BACKUP",
                            99, "BackupDriver", false, false, null),

                    new CreateScenario("T04: Provider já existente retorna o mesmo",
                            "New Name", ServiceType.PAYMENT, "EXISTING",
                            1, "ExistingDriver", true, true, "EXISTING")
            );
        }

        record CreateScenario(String description, String name, ServiceType serviceType, String code,
                Integer priority, String driverKey, boolean healthEnabled, boolean enabled,
                String existingCode) {}
    }

    @Nested
    @DisplayName("Atualização de Provider")
    class UpdateProvider {

        @ParameterizedTest
        @MethodSource("provideUpdateScenarios")
        @DisplayName("[CF] {0}")
        void update_Scenarios(UpdateScenario scenario) {
            ServiceProvider existing = createProvider(providerId, "OLD_CODE", "Old Provider");

            if (scenario.notFound()) {
                when(gateway.findById(providerId)).thenReturn(Optional.empty());
            } else {
                when(gateway.findById(providerId)).thenReturn(Optional.of(existing));
            }

            when(gateway.save(any(ServiceProvider.class))).thenAnswer(inv -> inv.getArgument(0));

            ServiceProviderRequest request = new ServiceProviderRequest(
                    scenario.newName(), scenario.newType(), scenario.newCode(),
                    scenario.newPriority(), scenario.newDriverKey(),
                    scenario.newHealthEnabled(), scenario.newEnabled());

            if (scenario.expectedError() != null) {
                assertThrows(scenario.expectedError(), () -> service.update(providerId, request));
            } else {
                ServiceProvider result = service.update(providerId, request);

                assertEquals(scenario.newName(), result.getName());
                assertEquals(scenario.newCode(), result.getCode());
                assertEquals(scenario.newType(), result.getServiceType());
            }
        }

        static Stream<UpdateScenario> provideUpdateScenarios() {
            return Stream.of(
                    new UpdateScenario("T05: Atualizar nome e código",
                            "New Name", ServiceType.PAYMENT, "NEW_CODE", 1, "Driver", true, true, null, false),

                    new UpdateScenario("T06: Atualizar prioridade",
                            "Provider", ServiceType.SHIPPING, "CODE", 99, "Driver", true, true, null, false),

                    new UpdateScenario("T07: Desabilitar provider",
                            "Provider", ServiceType.PAYMENT, "CODE", 1, "Driver", false, false, null, false),

                    new UpdateScenario("T08: Trocar tipo de serviço",
                            "Provider", ServiceType.MARKETPLACE, "CODE", 1, "Driver", true, true, null, false),

                    new UpdateScenario("T09: Atualizar provider inexistente",
                            "New", ServiceType.PAYMENT, "NEW", 1, "Driver", true, true,
                            NotFoundException.class, true)
            );
        }

        record UpdateScenario(String description, String newName, ServiceType newType, String newCode,
                Integer newPriority, String newDriverKey, boolean newHealthEnabled, boolean newEnabled,
                Class<? extends Exception> expectedError, boolean notFound) {}
    }

    @Nested
    @DisplayName("Toggle de Provider")
    class ToggleProvider {

        @Test
        @DisplayName("[CF] T10: Habilitar provider")
        void toggle_Enable_ShouldSetEnabledTrue() {
            ServiceProvider existing = createProvider(providerId, "CODE", "Provider");
            existing = ServiceProvider.builder()
                    .id(existing.getId())
                    .code(existing.getCode())
                    .name(existing.getName())
                    .serviceType(existing.getServiceType())
                    .enabled(false)
                    .build();

            when(gateway.findById(providerId)).thenReturn(Optional.of(existing));
            when(gateway.save(any(ServiceProvider.class))).thenAnswer(inv -> inv.getArgument(0));

            ServiceProvider result = service.toggle(providerId, true);

            assertTrue(result.isEnabled());
            verify(gateway).save(any(ServiceProvider.class));
        }

        @Test
        @DisplayName("[CF] T11: Desabilitar provider")
        void toggle_Disable_ShouldSetEnabledFalse() {
            ServiceProvider existing = createProvider(providerId, "CODE", "Provider");

            when(gateway.findById(providerId)).thenReturn(Optional.of(existing));
            when(gateway.save(any(ServiceProvider.class))).thenAnswer(inv -> inv.getArgument(0));

            ServiceProvider result = service.toggle(providerId, false);

            assertFalse(result.isEnabled());
        }

        @Test
        @DisplayName("[BC] T12: Toggle provider inexistente lança NotFoundException")
        void toggle_NotFound_ShouldThrow() {
            when(gateway.findById(providerId)).thenReturn(Optional.empty());

            assertThrows(NotFoundException.class, () -> service.toggle(providerId, true));
        }
    }

    @Nested
    @DisplayName("Deleção de Provider")
    class DeleteProvider {

        @Test
        @DisplayName("[CF] T13: Deletar provider existente")
        void delete_Existing_ShouldRemove() {
            ServiceProvider existing = createProvider(providerId, "CODE", "Provider");

            when(gateway.findById(providerId)).thenReturn(Optional.of(existing));

            assertDoesNotThrow(() -> service.delete(providerId));

            verify(gateway).deleteById(providerId);
        }

        @Test
        @DisplayName("[BC] T14: Deletar provider inexistente lança NotFoundException")
        void delete_NotFound_ShouldThrow() {
            when(gateway.findById(providerId)).thenReturn(Optional.empty());

            assertThrows(NotFoundException.class, () -> service.delete(providerId));

            verify(gateway, never()).deleteById(any());
        }
    }

    @Nested
    @DisplayName("Listagem e Busca")
    class QueryProviders {

        @Test
        @DisplayName("[CF] T15: Listar todos providers")
        void findAll_WithoutFilter_ShouldReturnAll() {
            List<ServiceProvider> providers = List.of(
                    createProvider("P1", "Provider 1"),
                    createProvider("P2", "Provider 2")
            );

            when(gateway.findAllByEnabled(null)).thenReturn(providers);

            List<ServiceProvider> result = service.findAllByEnabled(null);

            assertEquals(2, result.size());
        }

        @Test
        @DisplayName("[CF] T16: Listar providers habilitados")
        void findAll_EnabledOnly_ShouldReturnEnabled() {
            List<ServiceProvider> enabled = List.of(createProvider("P1", "Enabled"));

            when(gateway.findAllByEnabled(true)).thenReturn(enabled);

            List<ServiceProvider> result = service.findAllByEnabled(true);

            assertEquals(1, result.size());
        }

        @Test
        @DisplayName("[CF] T17: Buscar provider por ID")
        void findById_Existing_ShouldReturn() {
            ServiceProvider provider = createProvider(providerId, "CODE", "Provider");

            when(gateway.findById(providerId)).thenReturn(Optional.of(provider));

            ServiceProvider result = service.findById(providerId);

            assertNotNull(result);
            assertEquals(providerId, result.getId());
        }

        @Test
        @DisplayName("[BC] T18: Buscar provider inexistente lança NotFoundException")
        void findById_NotFound_ShouldThrow() {
            when(gateway.findById(providerId)).thenReturn(Optional.empty());

            assertThrows(NotFoundException.class, () -> service.findById(providerId));
        }

        @Test
        @DisplayName("[CF] T19: Lista vazia retorna corretamente")
        void findAllByEnabled_Empty_ShouldReturnEmptyList() {
            when(gateway.findAllByEnabled(true)).thenReturn(List.of());

            List<ServiceProvider> result = service.findAllByEnabled(true);

            assertTrue(result.isEmpty());
        }
    }

    @Nested
    @DisplayName("Segurança e Validação")
    class SecurityValidation {

        @Test
        @DisplayName("[SI] T20: Criar provider com dados sanitizados")
        void create_WithSanitizedData_ShouldPersist() {
            when(gateway.findByCode("SAFE_CODE")).thenReturn(Optional.empty());
            when(gateway.save(any(ServiceProvider.class))).thenAnswer(inv -> inv.getArgument(0));

            ServiceProviderRequest request = new ServiceProviderRequest(
                    "Safe Provider", ServiceType.PAYMENT, "SAFE_CODE", 1, "SafeDriver", true, true);

            ServiceProvider result = service.create(request);

            assertNotNull(result);
            assertEquals("SAFE_CODE", result.getCode());
        }

        @Test
        @DisplayName("[SI] T21: Driver key null não causa erro")
        void create_WithNullDriverKey_ShouldWork() {
            when(gateway.findByCode("CODE")).thenReturn(Optional.empty());
            when(gateway.save(any(ServiceProvider.class))).thenAnswer(inv -> inv.getArgument(0));

            ServiceProviderRequest request = new ServiceProviderRequest(
                    "Provider", ServiceType.PAYMENT, "CODE", 1, null, true, true);

            ServiceProvider result = service.create(request);

            assertNull(result.getDriverKey());
        }

        @Test
        @DisplayName("[SI] T22: Provider duplicado retorna existente (idempotência)")
        void create_DuplicateCode_ShouldReturnExisting() {
            ServiceProvider existing = createProvider("DUP_CODE", "Existing");

            when(gateway.findByCode("DUP_CODE")).thenReturn(Optional.of(existing));

            ServiceProviderRequest request = new ServiceProviderRequest(
                    "New Name", ServiceType.PAYMENT, "DUP_CODE", 1, "Driver", true, true);

            ServiceProvider result = service.create(request);

            assertEquals(existing.getId(), result.getId());
            assertEquals("Existing", result.getName());
            verify(gateway, never()).save(any());
        }
    }
}
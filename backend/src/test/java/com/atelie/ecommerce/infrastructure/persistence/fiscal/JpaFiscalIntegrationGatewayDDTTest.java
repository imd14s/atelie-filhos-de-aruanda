package com.atelie.ecommerce.infrastructure.persistence.fiscal;

import com.atelie.ecommerce.domain.fiscal.FiscalIntegration;
import com.atelie.ecommerce.infrastructure.persistence.fiscal.entity.FiscalIntegrationEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class JpaFiscalIntegrationGatewayDDTTest {

    @Mock
    private JpaFiscalIntegrationRepository repository;

    @InjectMocks
    private JpaFiscalIntegrationGateway gateway;

    private UUID integrationId;
    private Pageable pageable;

    @BeforeEach
    void setUp() {
        integrationId = UUID.randomUUID();
        pageable = PageRequest.of(0, 10);
    }

    private FiscalIntegrationEntity createEntity(String providerName, boolean active) {
        FiscalIntegrationEntity entity = new FiscalIntegrationEntity();
        entity.setId(integrationId);
        entity.setProviderName(providerName);
        entity.setApiUrl("https://api." + providerName.toLowerCase() + ".com.br");
        entity.setApiKey("api-key-" + providerName.toLowerCase());
        entity.setActive(active);
        entity.setCreatedAt(Instant.now());
        entity.setUpdatedAt(Instant.now());
        return entity;
    }

    @Nested
    @DisplayName("FindAll - Buscar todas as integrações")
    class FindAll {

        @ParameterizedTest
        @MethodSource("provideFindAllScenarios")
        @DisplayName("{0}")
        void findAll_Scenarios(FindAllScenario scenario) {
            if (scenario.hasIntegrations()) {
                List<FiscalIntegrationEntity> entities = List.of(
                    createEntity("NFe", true),
                    createEntity("NFSe", false)
                );
                when(repository.findAll(pageable)).thenReturn(new PageImpl<>(entities, pageable, entities.size()));
            } else {
                when(repository.findAll(pageable)).thenReturn(new PageImpl<>(Collections.emptyList(), pageable, 0));
            }

            Page<FiscalIntegration> result = gateway.findAll(pageable);

            if (scenario.hasIntegrations()) {
                assertFalse(result.isEmpty());
                assertEquals(2, result.getTotalElements());

                FiscalIntegration first = result.getContent().get(0);
                assertEquals("NFe", first.providerName());
                assertTrue(first.active());

                FiscalIntegration second = result.getContent().get(1);
                assertEquals("NFSe", second.providerName());
                assertFalse(second.active());
            } else {
                assertTrue(result.isEmpty());
                assertEquals(0, result.getTotalElements());
            }
        }

        static java.util.stream.Stream<FindAllScenario> provideFindAllScenarios() {
            return java.util.stream.Stream.of(
                new FindAllScenario("[CF] T01: Lista com integrações", true),
                new FindAllScenario("[BC] T02: Lista vazia", false)
            );
        }

        record FindAllScenario(String description, boolean hasIntegrations) {}
    }

    @Nested
    @DisplayName("FindByProviderName - Buscar por nome do provedor")
    class FindByProviderName {

        @ParameterizedTest
        @MethodSource("provideFindByProviderNameScenarios")
        @DisplayName("{0}")
        void findByProviderName_Scenarios(FindByProviderNameScenario scenario) {
            String providerName = "NFe";

            if (scenario.exists()) {
                when(repository.findByProviderName(providerName))
                    .thenReturn(Optional.of(createEntity(providerName, true)));
            } else {
                when(repository.findByProviderName(providerName)).thenReturn(Optional.empty());
            }

            Optional<FiscalIntegration> result = gateway.findByProviderName(providerName);

            if (scenario.exists()) {
                assertTrue(result.isPresent());
                assertEquals(providerName, result.get().providerName());
                assertTrue(result.get().active());
            } else {
                assertTrue(result.isEmpty());
            }
        }

        static java.util.stream.Stream<FindByProviderNameScenario> provideFindByProviderNameScenarios() {
            return java.util.stream.Stream.of(
                new FindByProviderNameScenario("[CF] T03: Provedor existe", true),
                new FindByProviderNameScenario("[BC] T04: Provedor não existe", false)
            );
        }

        record FindByProviderNameScenario(String description, boolean exists) {}
    }

    @Nested
    @DisplayName("Save - Salvar integração")
    class SaveIntegration {

        @Test
        @DisplayName("[CF] T05: Salvar nova integração")
        void save_NewIntegration() {
            FiscalIntegration domain = new FiscalIntegration(
                null,
                "NFe",
                "https://api.nfe.com.br",
                true,
                null,
                null
            );

            FiscalIntegrationEntity savedEntity = createEntity("NFe", true);
            when(repository.findByProviderName("NFe")).thenReturn(Optional.empty());
            when(repository.save(any(FiscalIntegrationEntity.class))).thenReturn(savedEntity);

            FiscalIntegration result = gateway.save(domain);

            assertNotNull(result);
            assertEquals("NFe", result.providerName());
            assertEquals("https://api.nfe.com.br", result.apiUrl());
            assertTrue(result.active());
            assertNotNull(result.id());
        }

        @Test
        @DisplayName("[CF] T06: Atualizar integração existente")
        void save_UpdateExisting() {
            FiscalIntegration domain = new FiscalIntegration(
                integrationId,
                "NFe",
                "https://api.nfe-v2.com.br",
                false,
                Instant.now(),
                Instant.now()
            );

            FiscalIntegrationEntity existingEntity = createEntity("NFe", true);

            FiscalIntegrationEntity updatedEntity = createEntity("NFe", false);
            updatedEntity.setApiUrl("https://api.nfe-v2.com.br");

            when(repository.findByProviderName("NFe")).thenReturn(Optional.of(existingEntity));
            when(repository.save(any(FiscalIntegrationEntity.class))).thenReturn(updatedEntity);

            FiscalIntegration result = gateway.save(domain);

            assertNotNull(result);
            assertEquals("https://api.nfe-v2.com.br", result.apiUrl());
            assertFalse(result.active());
        }

        @Test
        @DisplayName("[BC] T07: Salvar com providerName novo gera ID automaticamente")
        void save_GeneratesId() {
            FiscalIntegration domain = new FiscalIntegration(
                null,
                "NewProvider",
                "https://api.new.com",
                true,
                null,
                null
            );

            FiscalIntegrationEntity savedEntity = createEntity("NewProvider", true);
            when(repository.findByProviderName("NewProvider")).thenReturn(Optional.empty());
            when(repository.save(any(FiscalIntegrationEntity.class))).thenReturn(savedEntity);

            FiscalIntegration result = gateway.save(domain);

            assertNotNull(result);
            assertNotNull(result.id());
        }
    }

    @Nested
    @DisplayName("ExistsById - Verificar existência")
    class ExistsById {

        @ParameterizedTest
        @MethodSource("provideExistsByIdScenarios")
        @DisplayName("{0}")
        void existsById_Scenarios(ExistsByIdScenario scenario) {
            when(repository.existsById(integrationId)).thenReturn(scenario.exists());

            boolean result = gateway.existsById(integrationId);

            assertEquals(scenario.exists(), result);
        }

        static java.util.stream.Stream<ExistsByIdScenario> provideExistsByIdScenarios() {
            return java.util.stream.Stream.of(
                new ExistsByIdScenario("[CF] T08: ID existe", true),
                new ExistsByIdScenario("[BC] T09: ID não existe", false)
            );
        }

        record ExistsByIdScenario(String description, boolean exists) {}
    }

    @Nested
    @DisplayName("DeleteById - Deletar integração")
    class DeleteById {

        @Test
        @DisplayName("[CF] T10: Deletar por ID")
        void deleteById_Success() {
            doNothing().when(repository).deleteById(integrationId);

            gateway.deleteById(integrationId);

            verify(repository).deleteById(integrationId);
        }
    }

    @Nested
    @DisplayName("Mapeamento - Verificar conversão Entity/Domain via Save")
    class Mapping {

        @Test
        @DisplayName("[CF] T11: Mapear entity para domain ao salvar")
        void save_MapsAllFields() {
            FiscalIntegration domain = new FiscalIntegration(
                null,
                "TestProvider",
                "https://api.test.com",
                true,
                null,
                null
            );

            FiscalIntegrationEntity entity = createEntity("TestProvider", true);
            entity.setApiUrl("https://api.test.com");

            when(repository.findByProviderName("TestProvider")).thenReturn(Optional.empty());
            when(repository.save(any(FiscalIntegrationEntity.class))).thenReturn(entity);

            FiscalIntegration result = gateway.save(domain);

            assertNotNull(result);
            assertEquals("TestProvider", result.providerName());
            assertEquals("https://api.test.com", result.apiUrl());
            assertTrue(result.active());
            assertNotNull(result.createdAt());
            assertNotNull(result.updatedAt());
        }

        @Test
        @DisplayName("[BC] T12: Campos nulos são preservados no mapeamento via FindByProviderName")
        void findByProviderName_PreservesNullFields() {
            FiscalIntegrationEntity entity = new FiscalIntegrationEntity();
            entity.setId(integrationId);
            entity.setProviderName("TestProvider");
            entity.setApiUrl(null);
            entity.setActive(false);
            entity.setCreatedAt(null);
            entity.setUpdatedAt(null);

            when(repository.findByProviderName("TestProvider")).thenReturn(Optional.of(entity));

            Optional<FiscalIntegration> result = gateway.findByProviderName("TestProvider");

            assertTrue(result.isPresent());
            assertNull(result.get().apiUrl());
            assertNull(result.get().createdAt());
            assertNull(result.get().updatedAt());
        }
    }
}

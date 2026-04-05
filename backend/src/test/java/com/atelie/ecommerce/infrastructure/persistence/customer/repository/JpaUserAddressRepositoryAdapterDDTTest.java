package com.atelie.ecommerce.infrastructure.persistence.customer.repository;

import com.atelie.ecommerce.domain.customer.model.UserAddress;
import com.atelie.ecommerce.domain.customer.repository.UserAddressRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.customer.entity.UserAddressEntity;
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

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class JpaUserAddressRepositoryAdapterDDTTest {

    @Mock
    private JpaUserAddressRepository jpaRepository;

    @Mock
    private JpaUserRepository jpaUserRepository;

    @InjectMocks
    private JpaUserAddressRepositoryAdapter adapter;

    private UUID userId;
    private UUID addressId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        addressId = UUID.randomUUID();
    }

    @Nested
    @DisplayName("FindByUserId - Buscar Endereços por ID de Usuário")
    class FindByUserId {

        @ParameterizedTest
        @MethodSource("provideFindByUserIdScenarios")
        @DisplayName("[CF] {0}")
        void findByUserId_Scenarios(FindByUserIdScenario scenario) {
            if (scenario.hasAddresses()) {
                UserEntity user = mock(UserEntity.class);
                when(user.getId()).thenReturn(userId);

                UserAddressEntity entity = mock(UserAddressEntity.class);
                when(entity.getId()).thenReturn(addressId);
                when(entity.getUser()).thenReturn(user);
                when(entity.getLabel()).thenReturn("Casa");
                when(entity.getStreet()).thenReturn("Rua Teste");
                when(entity.getZipCode()).thenReturn("01000-000");
                when(entity.getIsDefault()).thenReturn(true);

                List<UserAddressEntity> entities = new ArrayList<>();
                entities.add(entity);
                when(jpaRepository.findByUserId(userId)).thenReturn(entities);
            } else {
                when(jpaRepository.findByUserId(userId)).thenReturn(new ArrayList<>());
            }

            List<UserAddress> result = adapter.findByUserId(userId);

            if (scenario.hasAddresses()) {
                assertFalse(result.isEmpty());
                assertEquals(1, result.size());
            } else {
                assertTrue(result.isEmpty());
            }
        }

        static java.util.stream.Stream<FindByUserIdScenario> provideFindByUserIdScenarios() {
            return java.util.stream.Stream.of(
                new FindByUserIdScenario("T01: Usuário com endereços retorna lista", true),
                new FindByUserIdScenario("T02: Usuário sem endereços retorna lista vazia", false)
            );
        }

        record FindByUserIdScenario(String description, boolean hasAddresses) {}
    }

    @Nested
    @DisplayName("FindById - Buscar Endereço por ID")
    class FindById {

        @ParameterizedTest
        @MethodSource("provideFindByIdScenarios")
        @DisplayName("[CF] {0}")
        void findById_Scenarios(FindByIdScenario scenario) {
            if (scenario.addressExists()) {
                UserEntity user = mock(UserEntity.class);
                when(user.getId()).thenReturn(userId);

                UserAddressEntity entity = mock(UserAddressEntity.class);
                when(entity.getId()).thenReturn(addressId);
                when(entity.getUser()).thenReturn(user);
                when(entity.getLabel()).thenReturn("Trabalho");
                when(entity.getStreet()).thenReturn("Av. Paulista");
                when(entity.getNumber()).thenReturn("100");
                when(entity.getCity()).thenReturn("São Paulo");
                when(entity.getState()).thenReturn("SP");
                when(entity.getZipCode()).thenReturn("01310-000");
                when(entity.getIsDefault()).thenReturn(false);

                when(jpaRepository.findById(addressId)).thenReturn(Optional.of(entity));
            } else {
                when(jpaRepository.findById(addressId)).thenReturn(Optional.empty());
            }

            Optional<UserAddress> result = adapter.findById(addressId);

            if (scenario.addressExists()) {
                assertTrue(result.isPresent());
                assertEquals(addressId, result.get().getId());
            } else {
                assertTrue(result.isEmpty());
            }
        }

        static java.util.stream.Stream<FindByIdScenario> provideFindByIdScenarios() {
            return java.util.stream.Stream.of(
                new FindByIdScenario("T03: Endereço existe retorna Optional com endereço", true),
                new FindByIdScenario("T04: Endereço não existe retorna Optional vazio", false)
            );
        }

        record FindByIdScenario(String description, boolean addressExists) {}
    }

    @Nested
    @DisplayName("FindByUserIdAndIsDefaultTrue - Buscar Endereço Padrão")
    class FindByUserIdAndIsDefaultTrue {

        @Test
        @DisplayName("[CF] T05: Buscar endereço padrão do usuário")
        void findByUserIdAndIsDefaultTrue_Success() {
            UserEntity user = mock(UserEntity.class);
            when(user.getId()).thenReturn(userId);

            UserAddressEntity entity = mock(UserAddressEntity.class);
            when(entity.getId()).thenReturn(addressId);
            when(entity.getUser()).thenReturn(user);
            when(entity.getLabel()).thenReturn("Casa");
            when(entity.getIsDefault()).thenReturn(true);

            List<UserAddressEntity> entities = new ArrayList<>();
            entities.add(entity);
            when(jpaRepository.findByUserIdAndIsDefaultTrue(userId)).thenReturn(entities);

            List<UserAddress> result = adapter.findByUserIdAndIsDefaultTrue(userId);

            assertFalse(result.isEmpty());
            assertTrue(result.get(0).getIsDefault());
        }
    }

    @Nested
    @DisplayName("Save - Salvar Endereço")
    class SaveAddress {

        @Test
        @DisplayName("[CF] T06: Salvar novo endereço")
        void save_NewAddress() {
            UserAddress address = UserAddress.builder()
                .userId(userId)
                .label("Casa")
                .street("Rua Nova")
                .zipCode("01000-000")
                .isDefault(true)
                .build();

            UserEntity user = mock(UserEntity.class);
            when(user.getId()).thenReturn(userId);
            when(jpaUserRepository.findById(userId)).thenReturn(Optional.of(user));

            UserAddressEntity savedEntity = mock(UserAddressEntity.class);
            when(savedEntity.getId()).thenReturn(addressId);
            when(savedEntity.getUser()).thenReturn(user);
            when(savedEntity.getLabel()).thenReturn("Casa");
            when(savedEntity.getIsDefault()).thenReturn(true);

            when(jpaRepository.save(any(UserAddressEntity.class))).thenReturn(savedEntity);

            UserAddress result = adapter.save(address);

            assertNotNull(result);
            assertEquals(userId, result.getUserId());
        }

        @Test
        @DisplayName("[BC] T07: Usuário não encontrado lança exceção")
        void save_UserNotFound() {
            UserAddress address = UserAddress.builder()
                .userId(userId)
                .label("Casa")
                .build();

            when(jpaUserRepository.findById(userId)).thenReturn(Optional.empty());

            assertThrows(IllegalArgumentException.class, () -> adapter.save(address));
        }
    }

    @Nested
    @DisplayName("DeleteById - Deletar Endereço")
    class DeleteById {

        @Test
        @DisplayName("[CF] T08: Deletar endereço por ID")
        void deleteById_Success() {
            doNothing().when(jpaRepository).deleteById(addressId);

            adapter.deleteById(addressId);

            verify(jpaRepository).deleteById(addressId);
        }
    }
}
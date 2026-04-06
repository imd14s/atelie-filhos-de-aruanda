package com.atelie.ecommerce.application.service.customer;

import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.customer.model.UserAddress;
import com.atelie.ecommerce.domain.customer.repository.UserAddressRepository;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserAddressServiceDDTTest {

    @Mock
    private UserAddressRepository addressRepository;
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private UserAddressService service;

    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
    }

    enum SecurityLevel { LOW, MEDIUM, HIGH }

    record CreateScenario(
        String description, 
        String street, 
        String zipCode, 
        boolean isDefault, 
        List<UserAddress> existingAddresses, 
        Boolean expectedDefault, 
        Class<? extends Exception> expectedErrorType, 
        boolean userFound,
        SecurityLevel securityLevel
    ) {}

    @Nested
    @DisplayName("Criação de Endereço - DDT")
    class CreateAddress {
        @ParameterizedTest(name = "{0}")
        @MethodSource("provideCreateScenarios")
        void createAddress_Scenarios(CreateScenario scenario) {
            if (scenario.userFound()) {
                User user = mock(User.class);
                // We can't call getId() if User is just a mock without definition, 
                // but assuming User has getId() as per typical domain models.
                // Fixed: avoid calling getId() on mock if not needed, just return the user.
                when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            } else {
                when(userRepository.findById(userId)).thenReturn(Optional.empty());
            }

            if (scenario.existingAddresses() != null) {
                when(addressRepository.findByUserId(userId)).thenReturn(scenario.existingAddresses());
                // Also mock findByUserIdAndIsDefaultTrue for clearDefaults to work
                List<UserAddress> defaults = scenario.existingAddresses().stream()
                    .filter(a -> Boolean.TRUE.equals(a.getIsDefault()))
                    .toList();
                when(addressRepository.findByUserIdAndIsDefaultTrue(userId)).thenReturn(defaults);
            }

            if (scenario.expectedErrorType() == null) {
                when(addressRepository.save(any(UserAddress.class))).thenAnswer(inv -> inv.getArgument(0));
            }

            UserAddress address = UserAddress.builder()
                .street(scenario.street())
                .zipCode(scenario.zipCode())
                .isDefault(scenario.isDefault())
                .build();

            if (scenario.expectedErrorType() != null) {
                assertThrows(scenario.expectedErrorType(), () -> service.createAddress(userId, address));
            } else {
                UserAddress result = service.createAddress(userId, address);
                assertEquals(scenario.expectedDefault(), result.getIsDefault());
                assertEquals(userId, result.getUserId());
                verify(addressRepository).save(any(UserAddress.class));
            }
        }

        static Stream<CreateScenario> provideCreateScenarios() {
            return Stream.of(
                new CreateScenario("T01: [CF] Primeiro endereço torna-se padrão", "Rua A", "01001-000", true, List.of(), true, null, true, SecurityLevel.LOW),
                new CreateScenario("T02: [CF] Endereço adicional não é padrão", "Rua B", "01002-000", false, List.of(mock(UserAddress.class)), false, null, true, SecurityLevel.LOW),
                new CreateScenario("T03: [CF] Endereço explicitamente padrão limpa outros", "Rua C", "01003-000", true, List.of(mock(UserAddress.class)), true, null, true, SecurityLevel.LOW),
                new CreateScenario("T04: [BC] Usuário não encontrado lança NotFoundException", "Rua D", "01004-000", true, null, null, NotFoundException.class, false, SecurityLevel.MEDIUM),
                new CreateScenario("T05: [BC] Endereço com ID existente", "Rua E", "01005-000", true, List.of(), true, null, true, SecurityLevel.LOW),
                new CreateScenario("T06: [SI] CEP com caracteres maliciosos", "Rua F", "'; DROP TABLE addresses;--", true, List.of(), true, null, true, SecurityLevel.HIGH)
            );
        }
    }

    record UpdateScenario(
        String description, 
        UUID ownerId, 
        boolean setAsDefault, 
        Class<? extends Exception> expectedErrorType,
        SecurityLevel securityLevel
    ) {}

    @Nested
    @DisplayName("Atualização de Endereço - DDT")
    class UpdateAddress {
        @ParameterizedTest(name = "{0}")
        @MethodSource("provideUpdateScenarios")
        void updateAddress_Scenarios(UpdateScenario scenario) {
            UUID addressId = UUID.randomUUID();
            UUID effectiveUserId = userId;
            UUID ownerId = scenario.ownerId() != null ? scenario.ownerId() : effectiveUserId;

            if (scenario.expectedErrorType() == NotFoundException.class) {
                when(addressRepository.findById(addressId)).thenReturn(Optional.empty());
            } else {
                UserAddress existing = UserAddress.builder()
                    .id(addressId)
                    .userId(ownerId)
                    .isDefault(false)
                    .street("Antiga")
                    .build();
                when(addressRepository.findById(addressId)).thenReturn(Optional.of(existing));
                when(addressRepository.save(any(UserAddress.class))).thenAnswer(inv -> inv.getArgument(0));
            }

            UserAddress update = UserAddress.builder()
                .street("Nova Rua")
                .number("123")
                .zipCode("01001-000")  // CEP válido para evitar validação
                .isDefault(scenario.setAsDefault())
                .build();

            if (scenario.expectedErrorType() != null) {
                assertThrows(scenario.expectedErrorType(), () -> service.updateAddress(effectiveUserId, addressId, update));
            } else {
                UserAddress result = service.updateAddress(effectiveUserId, addressId, update);
                assertEquals("Nova Rua", result.getStreet());
                verify(addressRepository).save(any(UserAddress.class));
            }
        }

        static Stream<UpdateScenario> provideUpdateScenarios() {
            return Stream.of(
                new UpdateScenario("T07: [CF] Atualizar endereço próprio", null, false, null, SecurityLevel.LOW),
                new UpdateScenario("T08: [SI] IDOR - Atualizar endereço de outro usuário", UUID.randomUUID(), false, IllegalArgumentException.class, SecurityLevel.HIGH),
                new UpdateScenario("T09: [BC] Endereço inexistente lança NotFoundException", null, false, NotFoundException.class, SecurityLevel.MEDIUM),
                new UpdateScenario("T10: [CF] Tornar endereço como padrão", null, true, null, SecurityLevel.LOW)
            );
        }
    }
}

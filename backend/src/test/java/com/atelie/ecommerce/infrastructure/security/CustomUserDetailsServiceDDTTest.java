package com.atelie.ecommerce.infrastructure.security;

import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * DDT: CustomUserDetailsServiceDDTTest
 * Matriz de dados para validação de carregamento de usuários.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: CustomUserDetailsService - Matriz de Carregamento de Usuários")
class CustomUserDetailsServiceDDTTest {

    @Mock
    private com.atelie.ecommerce.domain.auth.UserRepository userRepository;

    /**
     * Matriz de dados DDT para casos de carregamento de usuário.
     */
    static Stream<Arguments> userLoadingCases() {
        return Stream.of(
            Arguments.of("user@example.com", true, "valid user email"),
            Arguments.of("admin@example.com", true, "admin user"),
            Arguments.of("nonexistent@example.com", false, "user not found"),
            Arguments.of("", false, "empty email"),
            Arguments.of(null, false, "null email")
        );
    }

    @ParameterizedTest(name = "[{index}] {2}")
    @MethodSource("userLoadingCases")
    @DisplayName("DDT: User Loading")
    void loadUserByUsername_UserLoading(String email, boolean shouldFind, String description) {
        // Arrange
        CustomUserDetailsService service = new CustomUserDetailsService(userRepository);

        if (shouldFind) {
            com.atelie.ecommerce.domain.auth.model.User user = new com.atelie.ecommerce.domain.auth.model.User();
            user.setId(UUID.randomUUID());
            user.setEmail(email);
            user.setPassword("hashed_password");
            user.setRole(com.atelie.ecommerce.domain.auth.model.Role.CUSTOMER);
            user.setActive(true);

            when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));

            UserDetails result = service.loadUserByUsername(email);

            assertNotNull(result);
            assertEquals(email, result.getUsername());
            assertTrue(result.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_CUSTOMER")));
        } else {
            when(userRepository.findByEmail(email)).thenReturn(Optional.empty());

            assertThrows(UsernameNotFoundException.class, () -> {
                service.loadUserByUsername(email);
            });
        }
    }

    /**
     * Teste de invariante de segurança: Usuários inativos não devem ter acesso.
     */
    @ParameterizedTest
    @MethodSource("inactiveUserCases")
    @DisplayName("DDT: Security Invariant - Inactive Users Blocked")
    void securityInvariant_InactiveUsersBlocked(String email) {
        CustomUserDetailsService service = new CustomUserDetailsService(userRepository);

        com.atelie.ecommerce.domain.auth.model.User inactiveUser = new com.atelie.ecommerce.domain.auth.model.User();
        inactiveUser.setId(UUID.randomUUID());
        inactiveUser.setEmail(email);
        inactiveUser.setPassword("hashed_password");
        inactiveUser.setRole(com.atelie.ecommerce.domain.auth.model.Role.CUSTOMER);
        inactiveUser.setActive(false);

        when(userRepository.findByEmail(email)).thenReturn(Optional.of(inactiveUser));

        assertThrows(UsernameNotFoundException.class, () -> {
            service.loadUserByUsername(email);
        });
    }

    static Stream<Arguments> inactiveUserCases() {
        return Stream.of(
            Arguments.of("inactive@example.com"),
            Arguments.of("disabled@example.com")
        );
    }
}
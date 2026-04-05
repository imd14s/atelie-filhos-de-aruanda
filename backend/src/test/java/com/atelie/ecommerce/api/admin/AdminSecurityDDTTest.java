package com.atelie.ecommerce.api.admin;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.stream.Stream;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * DDT: Matriz de Segurança para Endpoints Administrativos.
 * Valida a "Indestrutibilidade" do controle de acesso em todos os controllers da Fase 0.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class AdminSecurityDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest(name = "Acesso Anônimo a {0} deve retornar 401 ou 403")
    @MethodSource("adminEndpoints")
    void anonymousAccess_ShouldBeForbidden(String method, String url) throws Exception {
        var request = switch (method) {
            case "GET" -> get(url);
            case "POST" -> post(url).contentType(MediaType.APPLICATION_JSON).content("{}");
            default -> get(url);
        };

        // Nota: Dependendo da configuração do Spring Security, pode retornar 401 (Unauthorized) ou 403 (Forbidden)
        mockMvc.perform(request)
                .andExpect(status().is(org.hamcrest.Matchers.anyOf(
                        org.hamcrest.Matchers.is(401),
                        org.hamcrest.Matchers.is(403)
                )));
    }

    @ParameterizedTest(name = "Usuário Comum (ROLE_USER) acessando {0} deve retornar 403")
    @MethodSource("adminEndpoints")
    @WithMockUser(roles = "USER")
    void userRoleAccess_ShouldBeForbidden(String method, String url) throws Exception {
        var request = switch (method) {
            case "GET" -> get(url);
            case "POST" -> post(url).contentType(MediaType.APPLICATION_JSON).content("{}");
            default -> get(url);
        };

        mockMvc.perform(request)
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "Administrador (ROLE_ADMIN) acessando {0} deve ser autorizado")
    @MethodSource("adminEndpoints")
    @WithMockUser(roles = "ADMIN")
    void adminRoleAccess_ShouldBeAuthorized(String method, String url) throws Exception {
        var request = switch (method) {
            case "GET" -> get(url);
            case "POST" -> post(url).contentType(MediaType.APPLICATION_JSON).content("{}");
            default -> get(url);
        };

        mockMvc.perform(request)
                .andExpect(status().is(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.anyOf(
                                org.hamcrest.Matchers.is(401),
                                org.hamcrest.Matchers.is(403)
                        )
                )));
    }

    private static Stream<Arguments> adminEndpoints() {
        return Stream.of(
            Arguments.of("GET", "/api/admin/configs"),
            Arguments.of("GET", "/api/admin/summary"),
            Arguments.of("GET", "/api/admin/coupons"),
            Arguments.of("GET", "/api/admin/feature-flags"),
            Arguments.of("GET", "/api/admin/orders"),
            Arguments.of("GET", "/api/admin/payments"),
            Arguments.of("GET", "/api/admin/providers"),
            Arguments.of("GET", "/api/admin/reviews"),
            Arguments.of("GET", "/api/admin/rules"),
            Arguments.of("GET", "/api/admin/users"),
            Arguments.of("GET", "/api/admin/audit-logs"),
            Arguments.of("POST", "/api/admin/cache/refresh"),
            // Novos endpoints administrativos (Blog & Inventário)
            Arguments.of("GET", "/api/admin/blog/posts"),
            Arguments.of("GET", "/api/admin/blog/categories"),
            Arguments.of("GET", "/api/admin/blog/comments"),
            Arguments.of("POST", "/api/admin/blog/posts"),
            Arguments.of("POST", "/api/inventory/123e4567-e89b-12d3-a456-426614174000")
        );
    }
}

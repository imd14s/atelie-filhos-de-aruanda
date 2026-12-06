package com.atelie.ecommerce.api.company;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import com.atelie.ecommerce.application.service.company.CompanyProfileService;
import com.atelie.ecommerce.domain.company.model.CompanyAddress;
import com.atelie.ecommerce.domain.company.model.CompanyProfile;
import com.atelie.ecommerce.infrastructure.security.CustomUserDetailsService;
import com.atelie.ecommerce.infrastructure.security.JwtAuthenticationFilter;
import com.atelie.ecommerce.infrastructure.security.TokenProvider;

import io.micrometer.core.instrument.MeterRegistry;

/**
 * Testes da API do cadastro da empresa: acesso do admin e dados públicos sem
 * informações sensíveis.
 */
@WebMvcTest({AdminCompanyProfileController.class, PublicCompanyProfileController.class})
@Import({com.atelie.ecommerce.infrastructure.config.security.SecurityConfig.class,
		com.atelie.ecommerce.infrastructure.security.AuthenticationConfig.class, CompanyProfileApiMapper.class})
class CompanyProfileControllerDDTTest {

	/** Habilita o {@code @PreAuthorize} e um registro de métricas real. */
	@org.springframework.boot.test.context.TestConfiguration
	@org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
	static class TestConfig {

		/**
		 * Registro de métricas em memória usado pelo tratador global de erros.
		 *
		 * @return registro simples
		 */
		@org.springframework.context.annotation.Bean
		MeterRegistry meterRegistry() {
			return new io.micrometer.core.instrument.simple.SimpleMeterRegistry();
		}
	}

	@Autowired
	private MockMvc mockMvc;

	@MockBean
	private CompanyProfileService profileService;
	@MockBean
	private TokenProvider tokenProvider;
	@MockBean
	private CustomUserDetailsService customUserDetailsService;
	@MockBean
	private PasswordEncoder passwordEncoder;
	@MockBean
	private JwtAuthenticationFilter jwtAuthenticationFilter;

	/**
	 * Faz o filtro JWT simulado repassar a requisição e prepara o cadastro.
	 *
	 * @throws Exception nunca, na simulação
	 */
	@BeforeEach
	void setUp() throws Exception {
		doAnswer(invocation -> {
			FilterChain chain = invocation.getArgument(2);
			chain.doFilter(invocation.<ServletRequest>getArgument(0), invocation.<ServletResponse>getArgument(1));
			return null;
		}).when(jwtAuthenticationFilter).doFilter(any(), any(), any());
		when(profileService.current()).thenReturn(new CompanyProfile(null, "Ateliê LTDA", "Ateliê",
				"11222333000181", "123456789012", "52998224725",
				new CompanyAddress("Praça da Sé", "100", null, "Sé", "São Paulo", "3550308", "SP", "01001000"),
				"contato@loja.com.br", "11952732432", "11952732432", "https://loja.com.br", null, null, null, null,
				null, null));
	}

	@Test
	@WithAnonymousUser
	@DisplayName("P01: dados públicos não expõem IE, CPF nem endereço completo")
	void publicProfile_ShouldHideSensitiveData() throws Exception {
		mockMvc.perform(get("/api/config/public/company")).andExpect(status().isOk())
				.andExpect(header().string("Cache-Control", "max-age=300, public"))
				.andExpect(jsonPath("$.name").value("Ateliê")).andExpect(jsonPath("$.cityName").value("São Paulo"))
				.andExpect(jsonPath("$.stateRegistration").doesNotExist())
				.andExpect(jsonPath("$.ownerDocument").doesNotExist()).andExpect(jsonPath("$.address").doesNotExist());
	}

	@Test
	@WithMockUser(roles = "EMPLOYEE")
	@DisplayName("P02: funcionário não altera o cadastro da empresa")
	void update_Employee_ShouldBeForbidden() throws Exception {
		mockMvc.perform(put("/api/admin/company").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("P03: admin lê o cadastro completo")
	void get_Admin_ShouldReturnFullProfile() throws Exception {
		mockMvc.perform(get("/api/admin/company")).andExpect(status().isOk())
				.andExpect(jsonPath("$.stateRegistration").value("123456789012"))
				.andExpect(jsonPath("$.address.cityIbgeCode").value("3550308"));
	}
}

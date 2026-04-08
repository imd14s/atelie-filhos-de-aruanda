package com.atelie.ecommerce.api.customer;

import com.atelie.ecommerce.EcommerceApplication;
import com.atelie.ecommerce.application.dto.customer.UserAddressRequest;
import com.atelie.ecommerce.application.dto.customer.UserAddressResponse;
import com.atelie.ecommerce.api.customer.mapper.UserAddressMapper;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.customer.UserAddressService;
import com.atelie.ecommerce.domain.customer.model.UserAddress;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = EcommerceApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserAddressControllerIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@MockBean
	private UserAddressService addressService;

	@MockBean
	private UserAddressMapper addressMapper;

	private UserPrincipal createMockUser() {
		return new UserPrincipal(
				UUID.randomUUID().toString(),
				"Test User",
				"test@example.com",
				"password",
				"http://photo.url",
				true,
				List.of(),
				false,
				null, null, null, null, null
		);
	}

	@Nested
	@DisplayName("Listar Endereços")
	class ListAddresses {

		@Test
		@WithMockUser
		@DisplayName("[ADDRESS] T01: Listar endereços do usuário autenticado")
		void listAddresses_ShouldReturn200() throws Exception {
			when(addressService.getUserAddresses(any())).thenReturn(List.of());

			mockMvc.perform(get("/api/addresses")
					.with(user(createMockUser())))
				.andExpect(status().isOk());
		}
	}

	@Nested
	@DisplayName("Criar Endereço")
	class CreateAddress {

		@ParameterizedTest
		@MethodSource("provideCreateScenarios")
		@WithMockUser
		@DisplayName("[ADDRESS] {0}")
		void createAddress_Scenarios(CreateScenario scenario) throws Exception {
			UserAddressRequest request = new UserAddressRequest(
				"Casa", "Main St", "123", null, "Neighborhood", "City", "SP", "12345-678", true
			);

			if (scenario.success()) {
				UserAddress mockAddress = UserAddress.create(UUID.randomUUID(), UUID.randomUUID(), "Casa", "Main St", "123", null, "Neighborhood", "City", "SP", "12345-678", true);
				when(addressMapper.toDomain(any())).thenReturn(mockAddress);
				when(addressService.createAddress(any(), any())).thenReturn(mockAddress);
				when(addressMapper.toResponse(any())).thenReturn(new UserAddressResponse(
					UUID.randomUUID(), "Casa", "Main St", "123", null, "Neighborhood", "City", "SP", "12345-678", true
				));
			} else {
				when(addressMapper.toDomain(any())).thenThrow(scenario.exception);
			}

			mockMvc.perform(post("/api/addresses")
					.with(user(createMockUser()))
					.contentType(MediaType.APPLICATION_JSON)
					.content(objectMapper.writeValueAsString(request)))
				.andExpect(scenario.expectedStatus);
		}

		static Stream<CreateScenario> provideCreateScenarios() {
			return Stream.of(
				new CreateScenario("T02: Criar endereço válido", true, null, status().isCreated()),
				new CreateScenario("T03: CEP inválido", false, new com.atelie.ecommerce.domain.exception.BusinessException("CEP inválido"), status().isUnprocessableEntity())
			);
		}

		record CreateScenario(String description, boolean success, Exception exception, org.springframework.test.web.servlet.ResultMatcher expectedStatus) {}
	}

	@Nested
	@DisplayName("Atualizar Endereço")
	class UpdateAddress {

		@ParameterizedTest
		@MethodSource("provideUpdateScenarios")
		@WithMockUser
		@DisplayName("[ADDRESS] {0}")
		void updateAddress_Scenarios(UpdateScenario scenario) throws Exception {
			UUID addressId = UUID.randomUUID();
			UserAddressRequest request = new UserAddressRequest(
				"Casa", "New St", "123", null, "Neighborhood", "City", "SP", "12345-678", true
			);

			if (scenario.success()) {
				UserAddress mockAddress = UserAddress.create(addressId, UUID.randomUUID(), "Casa", "New St", "123", null, "Neighborhood", "City", "SP", "12345-678", true);
				when(addressMapper.toDomain(any())).thenReturn(mockAddress);
				when(addressService.updateAddress(any(), eq(addressId), any())).thenReturn(mockAddress);
				when(addressMapper.toResponse(any())).thenReturn(new UserAddressResponse(
					addressId, "Casa", "New St", "123", null, "Neighborhood", "City", "SP", "12345-678", true
				));
			} else {
				when(addressMapper.toDomain(any())).thenReturn(UserAddress.create(addressId, UUID.randomUUID(), "Casa", "New St", "123", null, "Neighborhood", "City", "SP", "12345-678", true));
				when(addressService.updateAddress(any(), eq(addressId), any()))
					.thenThrow(scenario.exception);
			}

			mockMvc.perform(put("/api/addresses/" + addressId)
					.with(user(createMockUser()))
					.contentType(MediaType.APPLICATION_JSON)
					.content(objectMapper.writeValueAsString(request)))
				.andExpect(scenario.expectedStatus);
		}

		static Stream<UpdateScenario> provideUpdateScenarios() {
			return Stream.of(
				new UpdateScenario("T04: Atualizar endereço existente", true, null, status().isOk()),
				new UpdateScenario("T05: IDOR - Atualizar endereço de outro usuário", false, new com.atelie.ecommerce.domain.exception.UnauthorizedException("Acesso negado"), status().isUnauthorized())
			);
		}

		record UpdateScenario(String description, boolean success, Exception exception, org.springframework.test.web.servlet.ResultMatcher expectedStatus) {}
	}
}

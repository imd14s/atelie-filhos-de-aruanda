package com.atelie.ecommerce.application.dto.admin;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO para representação básica de usuários administrativos na listagem.
 * Concentra dados essenciais para o Dashboard Admin.
 */
public class StaffUserResponse {

	@JsonProperty("id")
	private final String identifier;
	private final String name;
	private final String email;
	private final String role;

	public StaffUserResponse(String identifier, String name, String email, String role) {
		this.identifier = identifier;
		this.name = name;
		this.email = email;
		this.role = role;
	}

	public String getIdentifier() {
		return identifier;
	}

	public String getName() {
		return name;
	}

	public String getEmail() {
		return email;
	}

	public String getRole() {
		return role;
	}

	public static StaffUserResponseBuilder builder() {
		return new StaffUserResponseBuilder();
	}

	public static class StaffUserResponseBuilder {
		private String identifier;
		private String name;
		private String email;
		private String role;

		public StaffUserResponseBuilder identifier(String identifier) {
			this.identifier = identifier;
			return this;
		}

		public StaffUserResponseBuilder name(String name) {
			this.name = name;
			return this;
		}

		public StaffUserResponseBuilder email(String email) {
			this.email = email;
			return this;
		}

		public StaffUserResponseBuilder role(String role) {
			this.role = role;
			return this;
		}

		public StaffUserResponse build() {
			return new StaffUserResponse(identifier, name, email, role);
		}
	}
}

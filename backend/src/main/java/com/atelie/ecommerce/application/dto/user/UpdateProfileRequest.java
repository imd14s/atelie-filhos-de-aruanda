package com.atelie.ecommerce.application.dto.user;

import java.time.LocalDate;

import jakarta.validation.constraints.Pattern;

public class UpdateProfileRequest {
	private String name;

	@Pattern(regexp = "^\\+?[1-9]\\d{9,14}$|^$", message = "Telefone deve conter apenas números (e opcionalmente +), entre 10 e 15 dígitos")
	private String cellphone;

	private String document;
	private String documentType;
	private LocalDate birthDate;
	private String gender;

	public UpdateProfileRequest() {
	}

	public UpdateProfileRequest(String name, String cellphone, String document, String documentType, LocalDate birthDate,
			String gender) {
		this.name = name;
		this.cellphone = cellphone;
		this.document = document;
		this.documentType = documentType;
		this.birthDate = birthDate;
		this.gender = gender;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getCellphone() {
		return cellphone;
	}

	public void setCellphone(String cellphone) {
		this.cellphone = cellphone;
	}

	public String getDocument() {
		return document;
	}

	public void setDocument(String document) {
		this.document = document;
	}

	public String getDocumentType() {
		return documentType;
	}

	public void setDocumentType(String documentType) {
		this.documentType = documentType;
	}

	public LocalDate getBirthDate() {
		return birthDate;
	}

	public void setBirthDate(LocalDate birthDate) {
		this.birthDate = birthDate;
	}

	public String getGender() {
		return gender;
	}

	public void setGender(String gender) {
		this.gender = gender;
	}

	public static UpdateProfileRequestBuilder builder() {
		return new UpdateProfileRequestBuilder();
	}

	public static class UpdateProfileRequestBuilder {
		private String name;
		private String cellphone;
		private String document;
		private String documentType;
		private LocalDate birthDate;
		private String gender;

		public UpdateProfileRequestBuilder name(String name) {
			this.name = name;
			return this;
		}

		public UpdateProfileRequestBuilder cellphone(String cellphone) {
			this.cellphone = cellphone;
			return this;
		}

		public UpdateProfileRequestBuilder document(String document) {
			this.document = document;
			return this;
		}

		public UpdateProfileRequestBuilder documentType(String documentType) {
			this.documentType = documentType;
			return this;
		}

		public UpdateProfileRequestBuilder birthDate(LocalDate birthDate) {
			this.birthDate = birthDate;
			return this;
		}

		public UpdateProfileRequestBuilder gender(String gender) {
			this.gender = gender;
			return this;
		}

		public UpdateProfileRequest build() {
			return new UpdateProfileRequest(name, cellphone, document, documentType, birthDate, gender);
		}
	}
}

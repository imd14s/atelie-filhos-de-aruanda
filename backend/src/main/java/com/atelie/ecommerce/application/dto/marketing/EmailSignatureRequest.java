package com.atelie.ecommerce.application.dto.marketing;

import java.util.UUID;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import com.atelie.ecommerce.domain.marketing.model.EmailSignature;
import com.fasterxml.jackson.annotation.JsonProperty;

public record EmailSignatureRequest(@NotBlank(message = "O nome da assinatura é obrigatório") String name,
@NotBlank(message = "O nome do proprietário é obrigatório") String ownerName, String role,
@Email(message = "E-mail inválido") @NotBlank(message = "O e-mail é obrigatório") String email, String whatsapp,
String logoUrl, String storeName, String storeUrl, String motto) {
	public String getTitle() {
		return name();
	}
public EmailSignature toDomain(@JsonProperty("id") UUID identifier) {
return EmailSignature.builder().id(identifier).name(name).ownerName(ownerName).role(role).email(email)
.whatsapp(whatsapp).logoUrl(logoUrl).storeName(storeName).storeUrl(storeUrl).motto(motto).build();
}
}

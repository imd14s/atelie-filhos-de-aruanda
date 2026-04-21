package com.atelie.ecommerce.application.dto.checkout;

import java.util.List;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import com.atelie.ecommerce.application.validator.ValidDocument;
import com.atelie.ecommerce.application.validator.ValidDocumentDynamically;
import com.atelie.ecommerce.application.validator.ValidPhoneBR;




@Data
@ValidDocumentDynamically(message = "{checkout.document.invalid}")
public class CheckoutCustomerRequest {

    @NotBlank(message = "{checkout.name.required}")
    @Size(min = 2, max = 100, message = "{checkout.name.size}")
    private String nome;

    @NotBlank(message = "{checkout.lastname.required}")
    @Size(min = 2, max = 100, message = "{checkout.lastname.size}")
    private String sobrenome;

    @NotBlank(message = "{checkout.email.required}")
    @Email(message = "{checkout.email.invalid}")
    private String email;

    @NotBlank(message = "{checkout.phone.required}")
    @ValidPhoneBR(message = "{checkout.phone.invalid}")
    private String telefone;

    @NotNull(message = "{checkout.documentType.required}")
    private ValidDocument.DocumentType tipoDocumento;

    @NotBlank(message = "{checkout.document.required}")
    private String documento;

    private List<String> items;
}
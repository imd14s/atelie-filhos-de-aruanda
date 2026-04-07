package com.atelie.ecommerce.api.common.dto;

import com.atelie.ecommerce.api.common.validator.ValidDocument;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DocumentValidateRequest {
    
    @NotBlank(message = "Documento é obrigatório")
    private String document;
    
    @NotNull(message = "Tipo de documento é obrigatório")
    private String documentType;
}

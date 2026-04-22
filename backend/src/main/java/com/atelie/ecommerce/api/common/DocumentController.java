package com.atelie.ecommerce.api.common;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.atelie.ecommerce.application.dto.common.DocumentValidateRequest;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
@Tag(name = "Documentos", description = "Validação de documentos (CPF/CNPJ)")
public class DocumentController {

    @PostMapping("/validate")
    @Operation(summary = "Valida um documento (CPF ou CNPJ)")
    public ResponseEntity<java.util.Map<String, Object>> validateDocument(@Valid @RequestBody DocumentValidateRequest request) {
        String document = request.getDocument().replaceAll("\\D", "");
        String type = request.getDocumentType().toUpperCase();
        
        boolean isValid;
        if ("CPF".equals(type)) {
            isValid = isValidCPF(document);
        } else if ("CNPJ".equals(type)) {
            isValid = isValidCNPJ(document);
        } else {
            throw new IllegalArgumentException("Tipo de documento inválido. Use CPF ou CNPJ.");
        }
        
        if (!isValid) {
            throw new IllegalArgumentException("Documento inválido.");
        }
        
        return ResponseEntity.ok(java.util.Map.of("valid", true));
    }
    
    private boolean isValidCPF(String cpf) {
        if (cpf.length() != 11) return false;
        if (cpf.chars().allMatch(c -> c == cpf.charAt(0))) return false;
        
        try {
            int digitSum = 0;
            for (int index = 0; index < 9; index++) {
                digitSum += Character.getNumericValue(cpf.charAt(index)) * (10 - index);
            }
            int remainder = digitSum % 11;
            int firstCheckDigit = remainder < 2 ? 0 : 11 - remainder;
            
            if (Character.getNumericValue(cpf.charAt(9)) != firstCheckDigit) return false;
            
            digitSum = 0;
            for (int index = 0; index < 10; index++) {
                digitSum += Character.getNumericValue(cpf.charAt(index)) * (11 - index);
            }
            remainder = digitSum % 11;
            int secondCheckDigit = remainder < 2 ? 0 : 11 - remainder;
            
            return Character.getNumericValue(cpf.charAt(10)) == secondCheckDigit;
        } catch (Exception entity) {
            return false;
        }
    }
    
    private boolean isValidCNPJ(String cnpj) {
        if (cnpj.length() != 14) return false;
        if (cnpj.chars().allMatch(c -> c == cnpj.charAt(0))) return false;
        
        try {
            int[] weightsFirst = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
            int[] weightsSecond = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
            
            int digitSum = 0;
            for (int index = 0; index < 12; index++) {
                digitSum += Character.getNumericValue(cnpj.charAt(index)) * weightsFirst[index];
            }
            int remainder = digitSum % 11;
            int firstCheckDigit = remainder < 2 ? 0 : 11 - remainder;
            
            if (Character.getNumericValue(cnpj.charAt(12)) != firstCheckDigit) return false;
            
            digitSum = 0;
            for (int index = 0; index < 13; index++) {
                digitSum += Character.getNumericValue(cnpj.charAt(index)) * weightsSecond[index];
            }
            remainder = digitSum % 11;
            int secondCheckDigit = remainder < 2 ? 0 : 11 - remainder;
            
            return Character.getNumericValue(cnpj.charAt(13)) == secondCheckDigit;
        } catch (Exception entity) {
            return false;
        }
    }
}

package com.atelie.ecommerce.application.validator;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.stereotype.Component;
import java.lang.reflect.Method;
import java.util.Optional;

@Component
public class ValidDocumentDynamicallyValidator implements ConstraintValidator<ValidDocumentDynamically, Object> {

    private final ValidCPFValidator cpfValidator;
    private final ValidCNPJValidator cnpjValidator;

    public ValidDocumentDynamicallyValidator(ValidCPFValidator cpfValidator, ValidCNPJValidator cnpjValidator) {
        this.cpfValidator = cpfValidator;
        this.cnpjValidator = cnpjValidator;
    }

    @Override
    public boolean isValid(Object value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }

        try {
            // Busca dinâmica compatível com Classes (Bean) e Records
            String documento = getFieldValue(value, "customerDocument", "documento")
                    .map(Object::toString)
                    .orElse(null);
            
            Object tipoDocumentoRaw = getFieldValue(value, "customerDocumentType", "tipoDocumento")
                    .orElse(null);

            if (documento == null || documento.isBlank()) {
                return true;
            }

            if (tipoDocumentoRaw == null) {
                return false;
            }

            ValidDocument.DocumentType documentType;
            if (tipoDocumentoRaw instanceof ValidDocument.DocumentType) {
                documentType = (ValidDocument.DocumentType) tipoDocumentoRaw;
            } else {
                // Suporte para String vindo do DTO
                documentType = ValidDocument.DocumentType.valueOf(tipoDocumentoRaw.toString().toUpperCase());
            }

            String docOnlyNumbers = documento.replaceAll("[^0-9]", "");

            if (documentType == ValidDocument.DocumentType.CPF) {
                return cpfValidator.isValid(docOnlyNumbers, null);
            } else if (documentType == ValidDocument.DocumentType.CNPJ) {
                return cnpjValidator.isValid(docOnlyNumbers, null);
            }

            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Tenta obter o valor de um campo por reflexão, suportando padrão Record (field()) e Bean (getField()).
     */
    private Optional<Object> getFieldValue(Object target, String... possibleNames) {
        Class<?> clazz = target.getClass();
        for (String name : possibleNames) {
            try {
                // Tenta padrão Record ou método direto
                Method method = clazz.getMethod(name);
                return Optional.ofNullable(method.invoke(target));
            } catch (Exception e1) {
                try {
                    // Tenta padrão Bean (getPrefix)
                    String capitalized = name.substring(0, 1).toUpperCase() + name.substring(1);
                    Method method = clazz.getMethod("get" + capitalized);
                    return Optional.ofNullable(method.invoke(target));
                } catch (Exception e2) {
                    // Ignora e tenta o próximo nome
                }
            }
        }
        return Optional.empty();
    }
}
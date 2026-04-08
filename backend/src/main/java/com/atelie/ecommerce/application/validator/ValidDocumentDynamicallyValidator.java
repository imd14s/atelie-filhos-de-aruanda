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
            String documento = getFieldValue(value, "customerDocument", "documento", "document")
                    .map(Object::toString)
                    .orElse(null);
            
            Object tipoDocumentoRaw = getFieldValue(value, "customerDocumentType", "tipoDocumento", "documentType")
                    .orElse(null);

            if (documento == null || documento.isBlank()) {
                System.out.println("[VALIDATOR] Documento NULO ou VAZIO para objeto: " + value.getClass().getSimpleName());
                return true;
            }

            if (tipoDocumentoRaw == null) {
                System.out.println("[VALIDATOR] TipoDocumento NULO para objeto: " + value.getClass().getSimpleName());
                return false;
            }

            System.out.println("[VALIDATOR] Doc: " + documento + " | Tipo: " + tipoDocumentoRaw);
            ValidDocument.DocumentType documentType;
            if (tipoDocumentoRaw instanceof ValidDocument.DocumentType) {
                documentType = (ValidDocument.DocumentType) tipoDocumentoRaw;
            } else {
                // Suporte para String vindo do DTO
                documentType = ValidDocument.DocumentType.valueOf(tipoDocumentoRaw.toString().toUpperCase());
            }

            String docOnlyNumbers = documento.replaceAll("[^0-9]", "");

            if (documentType == ValidDocument.DocumentType.CPF) {
                boolean valid = cpfValidator.isValid(docOnlyNumbers, null);
                System.out.println("[VALIDATOR] Resultado CPF: " + valid);
                return valid;
            } else if (documentType == ValidDocument.DocumentType.CNPJ) {
                boolean valid = cnpjValidator.isValid(docOnlyNumbers, null);
                System.out.println("[VALIDATOR] Resultado CNPJ: " + valid);
                return valid;
            }

            return true;
        } catch (Exception e) {
            System.out.println("[VALIDATOR] ERRO: " + e.getMessage());
            return false;
        }
    }

    /**
     * Tenta obter o valor de um campo por reflexão, suportando padrão Record (field()) e Bean (getField()).
     */
    private Optional<Object> getFieldValue(Object target, String... possibleNames) {
        Class<?> clazz = target.getClass();
        
        // Se for um record, podemos tentar acessar os componentes diretamente para maior performance/segurança
        if (clazz.isRecord()) {
            for (java.lang.reflect.RecordComponent comp : clazz.getRecordComponents()) {
                for (String name : possibleNames) {
                    if (comp.getName().equals(name)) {
                        try {
                            return Optional.ofNullable(comp.getAccessor().invoke(target));
                        } catch (Exception e) {
                            // Ignora e continua
                        }
                    }
                }
            }
        }

        // Fallback para POJOs normais (Beans) ou se a detecção de record falhar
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
package com.atelie.ecommerce.application.service.catalog.product;

import java.util.Random;

import org.springframework.stereotype.Service;

@Service
public class GtinGeneratorService {

    private final Random random = new Random();

    /**
     * Gera um EAN-13 válido iniciado com '2' (Uso interno/Restrito).
     * Formato: 2 + 11 dígitos aleatórios + Dígito Verificador.
     */
public String generateInternalEan13() {
    StringBuilder stringBuilder = new StringBuilder("2");
    for (int indexPosition = 0; indexPosition < 11; indexPosition++) {
        stringBuilder.append(random.nextInt(10));
    }
    String codeWithoutDigit = stringBuilder.toString();
    int checkDigit = calculateCheckDigit(codeWithoutDigit);
    return codeWithoutDigit + checkDigit;
}

private int calculateCheckDigit(String code) {
    int checkSum = 0;
    for (int indexPosition = 0; indexPosition < code.length(); indexPosition++) {
        int digit = Character.getNumericValue(code.charAt(indexPosition));
        if (indexPosition % 2 == 0) {
            checkSum += digit;
        } else {
            checkSum += digit * 3;
        }
    }
    int remainder = checkSum % 10;
    return (remainder == 0) ? 0 : 10 - remainder;
}
}

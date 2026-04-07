package com.atelie.ecommerce.infrastructure.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.encrypt.Encryptors;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.stereotype.Component;

@Component
public class EncryptionUtility {

    private final TextEncryptor encryptor;

    public EncryptionUtility(
            @Value("${app.encryption.key}") String encryptionKey,
            @Value("${app.encryption.salt}") String salt) {
        
        if (encryptionKey == null || encryptionKey.isBlank()) {
            throw new IllegalStateException("ENCRYPTION_KEY não configurada. Defina a variável app.encryption.key no application.yml ou variáveis de ambiente.");
        }
        
        String cleanSalt = salt != null ? salt.trim() : "5c0744940b5c369b";
        if (cleanSalt.length() > 16) {
            cleanSalt = cleanSalt.substring(0, 16);
        }
        this.encryptor = Encryptors.text(encryptionKey.trim(), cleanSalt);
    }

    public String encrypt(String text) {
        if (text == null)
            return null;
        return encryptor.encrypt(text);
    }

    public String decrypt(String encryptedText) {
        if (encryptedText == null)
            return null;
        try {
            return encryptor.decrypt(encryptedText);
        } catch (Exception e) {
            return null;
        }
    }
}

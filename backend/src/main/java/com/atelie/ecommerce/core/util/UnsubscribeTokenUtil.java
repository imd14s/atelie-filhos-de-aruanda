package com.atelie.ecommerce.core.util;

import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Utility for generating and validating HMAC-based unsubscribe tokens.
 * </p>
 * Tokens encode the recipient email and an expiration timestamp,
 * signed with HMAC-SHA256 to prevent tampering.
 * </p>
 * All methods are null-safe and never throw checked exceptions.
 */
public final class UnsubscribeTokenUtil {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final long TOKEN_VALIDITY_DAYS = 365L;
    private static final String FIELD_SEPARATOR = "|";

    private UnsubscribeTokenUtil() {}

    /**
     * Generates an unsubscribe token valid for {@link #TOKEN_VALIDITY_DAYS} days.
     *
     * @param recipient the subscriber's email (null-safe)
     * @param secretKey the HMAC signing key (null-safe)
     * @return hex-encoded token, or empty string if inputs are invalid
     */
    public static String generateToken(final String recipient, final String secretKey) {
        if (recipient == null || recipient.isBlank() || secretKey == null || secretKey.isBlank()) {
            return "";
        }
        long expiryEpoch = Instant.now().plusSeconds(TOKEN_VALIDITY_DAYS * 86400L).getEpochSecond();
        String payload = recipient + FIELD_SEPARATOR + expiryEpoch;
        String signature = hmacHex(payload, secretKey);
        if (signature.isEmpty()) {
            return "";
        }
        return bytesToHex((payload + FIELD_SEPARATOR + signature).getBytes());
    }

    /**
     * Validates an unsubscribe token.
     *
     * @param token     the hex-encoded token
     * @param secretKey the HMAC signing key
     * @return the recipient email if valid, null otherwise
     */
    public static String validateToken(final String token, final String secretKey) {
        if (token == null || token.isBlank() || secretKey == null || secretKey.isBlank()) {
            return null;
        }
        try {
            String decoded = new String(hexToBytes(token));
            int lastSep = decoded.lastIndexOf(FIELD_SEPARATOR);
            if (lastSep <= 0) {
                return null;
            }
            String payload = decoded.substring(0, lastSep);
            String signature = decoded.substring(lastSep + 1);
            int firstSep = payload.indexOf(FIELD_SEPARATOR);
            if (firstSep <= 0) {
                return null;
            }
            String recipient = payload.substring(0, firstSep);
            String expectedSig = hmacHex(payload, secretKey);
            if (!constantTimeEquals(signature, expectedSig)) {
                return null;
            }
            long expiryEpoch = Long.parseLong(payload.substring(firstSep + 1));
            if (Instant.now().getEpochSecond() > expiryEpoch) {
                return null;
            }
            return recipient;
        } catch (Exception exception) {
            return null;
        }
    }

    /**
     * Computes HMAC-SHA256 hex digest.
     */
    private static String hmacHex(final String data, final String secretKey) {
        try {
            Mac hmacMac = Mac.getInstance(HMAC_ALGORITHM);
            SecretKeySpec keySpec = new SecretKeySpec(secretKey.getBytes(), HMAC_ALGORITHM);
            hmacMac.init(keySpec);
            return bytesToHex(hmacMac.doFinal(data.getBytes()));
        } catch (NoSuchAlgorithmException | InvalidKeyException exception) {
            return "";
        }
    }

    private static String bytesToHex(final byte[] bytes) {
        StringBuilder hexString = new StringBuilder(bytes.length * 2);
        for (byte singleByte : bytes) {
            hexString.append(String.format("%02x", singleByte & 0xff));
        }
        return hexString.toString();
    }

    private static byte[] hexToBytes(final String hexString) {
        int stringLength = hexString.length();
        byte[] byteData = new byte[stringLength / 2];
        for (int index = 0; index < stringLength; index += 2) {
            byteData[index / 2] = (byte) ((Character.digit(hexString.charAt(index), 16) << 4)
                    + Character.digit(hexString.charAt(index + 1), 16));
        }
        return byteData;
    }

    private static boolean constantTimeEquals(final String first, final String second) {
        if (first == null || second == null) return false;
        if (first.length() != second.length()) return false;
        int result = 0;
        for (int index = 0; index < first.length(); index++) {
            result |= first.charAt(index) ^ second.charAt(index);
        }
        return result == 0;
    }
}

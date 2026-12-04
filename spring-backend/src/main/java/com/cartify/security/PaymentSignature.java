package com.cartify.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class PaymentSignature {
    private PaymentSignature() {}

    public static boolean matches(String secret, byte[] body, String signature) {
        if (secret == null || secret.isBlank() || signature == null || !signature.matches("[0-9a-fA-F]{64}")) return false;
        try {
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return MessageDigest.isEqual(mac.doFinal(body), HexFormat.of().parseHex(signature));
        } catch (GeneralSecurityException error) {
            throw new IllegalStateException("HMAC SHA-256 unavailable", error);
        }
    }
}

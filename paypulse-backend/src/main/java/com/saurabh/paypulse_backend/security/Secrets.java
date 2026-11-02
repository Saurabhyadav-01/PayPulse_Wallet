package com.saurabh.paypulse_backend.security;

import static java.nio.charset.StandardCharsets.UTF_8;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.ByteBuffer;
import java.security.*;
import java.util.*;

import javax.crypto.*;
import javax.crypto.spec.*;

@Component
public class Secrets {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Base64.Encoder URL = Base64.getUrlEncoder().withoutPadding();
    private final SecretKeySpec dataKey;

    public Secrets(
            @Value("${paypulse.data-key}") String key,
            @Value("${paypulse.jwt-secret}") String jwt) {
        byte[] bytes = Base64.getDecoder().decode(key);
        if (bytes.length != 32 || MessageDigest.isEqual(bytes, Base64.getDecoder().decode(jwt))) {
            throw new IllegalArgumentException(
                    "DATA_KEY_BASE64 must be an independent 32 byte key");
        }
        dataKey = new SecretKeySpec(bytes, "AES");
    }

    public static String random() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return URL.encodeToString(bytes);
    }

    public static String hash(String input) {
        try {
            return HexFormat.of()
                    .formatHex(MessageDigest.getInstance("SHA-256").digest(input.getBytes(UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public String seal(String value, String context) {
        try {
            byte[] iv = new byte[12];
            RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, dataKey, new GCMParameterSpec(128, iv));
            cipher.updateAAD(context.getBytes(UTF_8));
            byte[] body = cipher.doFinal(value.getBytes(UTF_8));
            return URL.encodeToString(
                    ByteBuffer.allocate(iv.length + body.length).put(iv).put(body).array());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public String open(String value, String context) {
        try {
            byte[] raw = Base64.getUrlDecoder().decode(value);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, dataKey, new GCMParameterSpec(128, raw, 0, 12));
            cipher.updateAAD(context.getBytes(UTF_8));
            return new String(cipher.doFinal(raw, 12, raw.length - 12), UTF_8);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Protected value could not be opened", e);
        }
    }

    public static String sign(String secret, String input) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(input.getBytes(UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}

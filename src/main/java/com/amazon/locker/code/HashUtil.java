package com.amazon.locker.code;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Salted SHA-256 hashing for access codes (plaintext is never persisted). */
public final class HashUtil {

    private HashUtil() {}

    public static String hash(String value, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest((salt + value).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("Hashing failed", e);
        }
    }
}

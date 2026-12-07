package com.campusgrid.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/** Salted SHA-256 password hashes, stored as "salt$hash". */
public class Passwords {
    private static final SecureRandom RANDOM = new SecureRandom();

    public static String hash(String raw) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        String s = hex(salt);
        return s + "$" + digest(s, raw);
    }

    public static boolean matches(String raw, String stored) {
        if (raw == null || stored == null) return false;
        int at = stored.indexOf('$');
        if (at < 0) return false;
        String salt = stored.substring(0, at);
        return MessageDigest.isEqual(digest(salt, raw).getBytes(StandardCharsets.UTF_8),
                stored.substring(at + 1).getBytes(StandardCharsets.UTF_8));
    }

    private static String digest(String salt, String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return hex(md.digest((salt + raw).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02x", b));
        return sb.toString();
    }
}

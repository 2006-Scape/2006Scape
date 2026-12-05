package com.rs2.game.players;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public final class PasswordStorage {
    private static final String TAG = "pbkdf2-sha256";
    private static final int ROUNDS = 600_000;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BYTES = 32;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordStorage() {}

    public static String hash(String password) {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        Base64.Encoder encoder = Base64.getEncoder();
        return TAG + "$" + ROUNDS + "$" + encoder.encodeToString(salt)
                + "$" + encoder.encodeToString(derive(password, salt, ROUNDS));
    }

    static boolean isCurrent(String stored) {
        return stored != null && stored.startsWith(TAG + "$");
    }

    public static boolean verify(String password, String stored) {
        if (password == null || password.isEmpty() || password.length() > 128 || stored == null) {
            return false;
        }
        if (isCurrent(stored)) {
            try {
                String[] fields = stored.split("\\$", -1);
                if (fields.length != 4) return false;
                int rounds = Integer.parseInt(fields[1]);
                if (rounds < 100_000 || rounds > 1_200_000) return false;
                byte[] salt = Base64.getDecoder().decode(fields[2]);
                byte[] expected = Base64.getDecoder().decode(fields[3]);
                if (salt.length != SALT_BYTES || expected.length != HASH_BYTES) return false;
                return MessageDigest.isEqual(expected, derive(password, salt, rounds));
            } catch (IllegalArgumentException invalid) {
                return false;
            }
        }
        if (isLegacyHash(stored)) {
            return constantTime(legacyHash(password), stored);
        }
        // Old saves also allowed case-insensitive plaintext passwords.
        // Preserve that compatibility only for a login that can migrate the credential.
        return stored.length() <= 39 && constantTime(password.toLowerCase(java.util.Locale.ROOT),
                stored.toLowerCase(java.util.Locale.ROOT));
    }

    static boolean isLegacyHash(String stored) {
        return stored != null && stored.matches("[A-Za-z0-9+/]{43}=");
    }

    static String legacyHash(String password) {
        try {
            byte[] md5 = MessageDigest.getInstance("MD5").digest(password.getBytes(StandardCharsets.UTF_8));
            byte[] intermediate = Base64.getEncoder().encode(md5);
            return Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(intermediate));
        } catch (GeneralSecurityException error) {
            throw new IllegalStateException("Legacy password verifier unavailable", error);
        }
    }

    private static boolean constantTime(String left, String right) {
        return MessageDigest.isEqual(left.getBytes(StandardCharsets.UTF_8), right.getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] derive(String password, byte[] salt, int rounds) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, rounds, HASH_BYTES * 8);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException error) {
            throw new IllegalStateException("Password verifier unavailable", error);
        } finally {
            spec.clearPassword();
        }
    }
}

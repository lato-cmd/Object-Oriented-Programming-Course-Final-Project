package util;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Locale;

/**
 * Password hashing and verification utility for the
 * Shaggar Institute of Technology (SIT) IT Asset Checkout System.
 *
 * Uses built-in JDK SHA-256 hashing with zero external dependencies so
 * data/users.csv stores fixed-length hex digests rather than plaintext.
 *
 * Package: util
 * Group: Electrical Group 3 (CS 2010)
 */
public final class PasswordUtil {

    private static final String HASH_ALGORITHM = "SHA-256";
    private static final int SHA256_HEX_LENGTH = 64;
    private static final char[] HEX_CHARS = "0123456789abcdef".toCharArray();

    // Prevent instantiation since this class exposes static helper methods only
    private PasswordUtil() {
    }

    /**
     * Hashes a raw password string into a 64-character lowercase SHA-256 hex digest.
     * Note: leading/trailing spaces are preserved if the password is not blank.
     */
    public static String hashPassword(String rawPassword) {
        if (rawPassword == null || rawPassword.trim().isEmpty()) {
            throw new IllegalArgumentException("Password cannot be empty.");
        }
        byte[] bytes = rawPassword.getBytes(StandardCharsets.UTF_8);
        try {
            return hashBytes(bytes);
        } finally {
            Arrays.fill(bytes, (byte) 0);
        }
    }

    /**
     * Overload tailored for Swing's JPasswordField.getPassword() char[].
     * Does not erase the caller's array so callers can compare confirm-password
     * fields first; callers should clear the char[] with Arrays.fill afterwards.
     */
    public static String hashPassword(char[] rawPassword) {
        if (rawPassword == null || rawPassword.length == 0 || isAllWhitespace(rawPassword)) {
            throw new IllegalArgumentException("Password cannot be empty.");
        }
        ByteBuffer buffer = StandardCharsets.UTF_8.encode(CharBuffer.wrap(rawPassword));
        byte[] bytes = Arrays.copyOfRange(buffer.array(), buffer.position(), buffer.limit());
        Arrays.fill(buffer.array(), (byte) 0);
        try {
            return hashBytes(bytes);
        } finally {
            Arrays.fill(bytes, (byte) 0);
        }
    }

    /**
     * Verifies a raw password string against a stored SHA-256 hex digest using
     * a constant-time byte comparison. Returns false on null, blank, or malformed input.
     */
    public static boolean verifyPassword(String rawPassword, String storedHash) {
        if (rawPassword == null || rawPassword.trim().isEmpty() || !isValidHash(storedHash)) {
            return false;
        }
        byte[] expected = storedHash.trim().toLowerCase(Locale.US).getBytes(StandardCharsets.UTF_8);
        byte[] actual = hashPassword(rawPassword).getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(expected, actual);
    }

    /**
     * Convenience overload for verifying JPasswordField input against a stored hash.
     */
    public static boolean verifyPassword(char[] rawPassword, String storedHash) {
        if (rawPassword == null || rawPassword.length == 0
                || isAllWhitespace(rawPassword) || !isValidHash(storedHash)) {
            return false;
        }
        byte[] expected = storedHash.trim().toLowerCase(Locale.US).getBytes(StandardCharsets.UTF_8);
        byte[] actual = hashPassword(rawPassword).getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(expected, actual);
    }

    /**
     * Checks whether a string looks like a valid 64-character SHA-256 hex digest
     * (useful when validating rows loaded from data/users.csv).
     */
    public static boolean isValidHash(String value) {
        if (value == null) {
            return false;
        }
        String trimmed = value.trim();
        if (trimmed.length() != SHA256_HEX_LENGTH) {
            return false;
        }
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            boolean isDigit = c >= '0' && c <= '9';
            boolean isLowerHex = c >= 'a' && c <= 'f';
            boolean isUpperHex = c >= 'A' && c <= 'F';
            if (!isDigit && !isLowerHex && !isUpperHex) {
                return false;
            }
        }
        return true;
    }

    // -------------------------------------------------------------------------
    // Internal helpers
    // -------------------------------------------------------------------------

    private static String hashBytes(byte[] inputBytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance(HASH_ALGORITHM);
            return bytesToHex(digest.digest(inputBytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(
                    HASH_ALGORITHM + " algorithm is unavailable in this Java runtime.", ex
            );
        }
    }

    private static String bytesToHex(byte[] bytes) {
        char[] hex = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int value = bytes[i] & 0xFF;
            hex[i * 2] = HEX_CHARS[value >>> 4];
            hex[i * 2 + 1] = HEX_CHARS[value & 0x0F];
        }
        return new String(hex);
    }

    private static boolean isAllWhitespace(char[] chars) {
        for (char c : chars) {
            if (!Character.isWhitespace(c)) {
                return false;
            }
        }
        return true;
    }
}
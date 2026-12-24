package util;

import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Centralized input validation and parsing utility for the
 * Shaggar Institute of Technology (SIT) IT Asset Checkout System.
 *
 * Keeps format rules consistent across Swing forms and service classes
 * with zero external dependencies or coupling to model/ui packages.
 *
 * Package: util
 * Group: Electrical Group 3 (CS 2010)
 */
public final class ValidationUtil {

    public static final int MIN_PASSWORD_LENGTH = 6;
    public static final String STORAGE_DELIMITER = "|";

    // Official student ID pattern from group roster: SIT-ST-YYYY-XXXXX
    private static final Pattern SIT_STUDENT_ID_PATTERN =
            Pattern.compile("^SIT-ST-\\d{4}-\\d{5}$");

    // Matching staff and administrator ID conventions for this system
    private static final Pattern SIT_STAFF_ID_PATTERN =
            Pattern.compile("^SIT-SF-\\d{4}-\\d{5}$");
    private static final Pattern SIT_ADMIN_ID_PATTERN =
            Pattern.compile("^SIT-AD-\\d{4}-\\d{5}$");

    // Asset IDs such as LAP-001, TAB-004, NET-012
    private static final Pattern ASSET_ID_PATTERN =
            Pattern.compile("^[A-Z]{2,5}-\\d{3,6}$");

    // Prevent instantiation since this class exposes static helper methods only
    private ValidationUtil() {
    }

    // -------------------------------------------------------------------------
    // Generic text checks & sanitization
    // -------------------------------------------------------------------------

    /**
     * Ensures a text field is non-null and not blank, returning the trimmed value.
     */
    public static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be empty.");
        }
        return value.trim();
    }

    /**
     * Strips storage delimiters and line breaks so user notes cannot corrupt CSV rows.
     */
    public static String sanitizeForStorage(String value) {
        if (value == null) {
            return "";
        }
        return value.replace(STORAGE_DELIMITER, "/")
                .replace("\r", " ")
                .replace("\n", " ")
                .trim();
    }

    // -------------------------------------------------------------------------
    // SIT User ID & Asset ID validation
    // -------------------------------------------------------------------------

    public static boolean isValidStudentId(String userId) {
        return matchesPattern(userId, SIT_STUDENT_ID_PATTERN);
    }

    public static boolean isValidStaffId(String userId) {
        return matchesPattern(userId, SIT_STAFF_ID_PATTERN);
    }

    public static boolean isValidAdminId(String userId) {
        return matchesPattern(userId, SIT_ADMIN_ID_PATTERN);
    }

    /**
     * Validates a student ID (SIT-ST-YYYY-XXXXX) and returns the normalized uppercase ID.
     */
    public static String validateStudentId(String userId) {
        String normalized = requireNonBlank(userId, "Student ID").toUpperCase(Locale.US);
        if (!SIT_STUDENT_ID_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                    "Student ID must follow the format SIT-ST-YYYY-XXXXX (e.g., SIT-ST-2029-00226)."
            );
        }
        return normalized;
    }

    /**
     * Validates a staff borrower ID (SIT-SF-YYYY-XXXXX) and returns the normalized uppercase ID.
     */
    public static String validateStaffId(String userId) {
        String normalized = requireNonBlank(userId, "Staff ID").toUpperCase(Locale.US);
        if (!SIT_STAFF_ID_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                    "Staff ID must follow the format SIT-SF-YYYY-XXXXX (e.g., SIT-SF-2026-00012)."
            );
        }
        return normalized;
    }

    /**
     * Validates a borrower ID according to whether the registering account is staff or student.
     */
    public static String validateBorrowerId(String userId, boolean isStaff) {
        return isStaff ? validateStaffId(userId) : validateStudentId(userId);
    }

    /**
     * Validates an administrator ID (SIT-AD-YYYY-XXXXX) and returns the normalized uppercase ID.
     */
    public static String validateAdminId(String userId) {
        String normalized = requireNonBlank(userId, "Admin ID").toUpperCase(Locale.US);
        if (!SIT_ADMIN_ID_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                    "Admin ID must follow the format SIT-AD-YYYY-XXXXX (e.g., SIT-AD-2026-00001)."
            );
        }
        return normalized;
    }

    public static boolean isValidAssetId(String assetId) {
        return matchesPattern(assetId, ASSET_ID_PATTERN);
    }

    /**
     * Validates an asset ID (e.g., LAP-001, TAB-002, NET-003) and returns it in uppercase.
     */
    public static String validateAssetId(String assetId) {
        String normalized = requireNonBlank(assetId, "Asset ID").toUpperCase(Locale.US);
        if (!ASSET_ID_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                    "Asset ID must use 2-5 letters, a hyphen, and 3-6 digits (e.g., LAP-001, TAB-002, NET-003)."
            );
        }
        return normalized;
    }

    // -------------------------------------------------------------------------
    // Email & password validation
    // -------------------------------------------------------------------------

    /**
     * Checks email structure using the same rules enforced by model.User.
     */
    public static boolean isValidEmail(String email) {
        if (email == null) {
            return false;
        }
        String cleaned = email.trim().toLowerCase(Locale.US);
        if (cleaned.isEmpty() || containsWhitespace(cleaned) || cleaned.contains("..")) {
            return false;
        }
        int atIndex = cleaned.indexOf('@');
        if (atIndex <= 0 || atIndex != cleaned.lastIndexOf('@')) {
            return false;
        }
        String domain = cleaned.substring(atIndex + 1);
        int dotIndex = domain.indexOf('.');
        return dotIndex > 0 && dotIndex < domain.length() - 1 && !domain.endsWith(".");
    }

    /**
     * Validates and normalizes an email address to lowercase.
     */
    public static String validateEmail(String email) {
        String cleaned = requireNonBlank(email, "Email").toLowerCase(Locale.US);
        if (!isValidEmail(cleaned)) {
            throw new IllegalArgumentException("Please enter a valid email address (e.g., name@sit.edu.et).");
        }
        return cleaned;
    }

    /**
     * Checks password strength rules for registration (non-blank and at least 6 characters).
     */
    public static void validatePassword(String password) {
        if (password == null || password.trim().isEmpty()) {
            throw new IllegalArgumentException("Password cannot be empty.");
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "Password must be at least " + MIN_PASSWORD_LENGTH + " characters long."
            );
        }
    }

    /**
     * Overload tailored for Swing's JPasswordField.getPassword() char[].
     */
    public static void validatePassword(char[] password) {
        if (password == null || password.length == 0 || isAllWhitespace(password)) {
            throw new IllegalArgumentException("Password cannot be empty.");
        }
        if (password.length < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "Password must be at least " + MIN_PASSWORD_LENGTH + " characters long."
            );
        }
    }

    /**
     * Ensures password and confirmation inputs match exactly.
     */
    public static void validatePasswordsMatch(char[] password, char[] confirmPassword) {
        if (password == null || confirmPassword == null || !Arrays.equals(password, confirmPassword)) {
            throw new IllegalArgumentException("Passwords do not match.");
        }
    }

    // -------------------------------------------------------------------------
    // Numeric parsing helpers for Swing JTextField inputs
    // -------------------------------------------------------------------------

    /**
     * Parses a strictly positive integer (e.g., RAM in GB, tablet storage in GB).
     */
    public static int parsePositiveInt(String raw, String fieldName) {
        String cleaned = requireNonBlank(raw, fieldName);
        int value;
        try {
            value = Integer.parseInt(cleaned);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(fieldName + " must be a whole number.");
        }
        if (value <= 0) {
            throw new IllegalArgumentException(fieldName + " must be greater than 0.");
        }
        return value;
    }

    /**
     * Parses a zero-or-positive integer (e.g., network device port count, where 0 = cable/N/A).
     */
    public static int parseNonNegativeInt(String raw, String fieldName) {
        String cleaned = requireNonBlank(raw, fieldName);
        int value;
        try {
            value = Integer.parseInt(cleaned);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(fieldName + " must be a whole number.");
        }
        if (value < 0) {
            throw new IllegalArgumentException(fieldName + " cannot be negative.");
        }
        return value;
    }

    /**
     * Parses a strictly positive decimal number (e.g., tablet screen size in inches).
     */
    public static double parsePositiveDouble(String raw, String fieldName) {
        String cleaned = requireNonBlank(raw, fieldName);
        double value;
        try {
            value = Double.parseDouble(cleaned);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(fieldName + " must be a valid number.");
        }
        if (Double.isNaN(value) || Double.isInfinite(value) || value <= 0.0) {
            throw new IllegalArgumentException(fieldName + " must be greater than 0.");
        }
        return value;
    }

    // -------------------------------------------------------------------------
    // Internal helpers
    // -------------------------------------------------------------------------

    private static boolean matchesPattern(String value, Pattern pattern) {
        if (value == null) {
            return false;
        }
        String normalized = value.trim().toUpperCase(Locale.US);
        return pattern.matcher(normalized).matches();
    }

    private static boolean containsWhitespace(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (Character.isWhitespace(text.charAt(i))) {
                return true;
            }
        }
        return false;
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
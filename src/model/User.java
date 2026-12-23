package model;

/**
 * Abstract parent class of every account in the system.
 * Shared data and checks live here. Each subclass gives its own role
 * and its own item limit.
 */
public abstract class User {

    // Encapsulation: all fields are private
    private final String userId;   // never changes after creation
    private String fullName;
    private String email;
    private String password;

    public User(String userId, String fullName, String email, String password) {
        if (userId == null || userId.trim().isEmpty()) {
            throw new IllegalArgumentException("User ID cannot be empty.");
        }
        this.userId = userId.trim();
        setFullName(fullName);
        setEmail(email);
        setPassword(password);
    }

    // ---------- Abstract methods (every subclass MUST write these) ----------

    /** The role name, e.g. "Borrower" or "Administrator". */
    public abstract String getRole();

    /** How many items this kind of user may have on loan at the same time. */
    public abstract int getMaxAllowedItems();

    // ---------- Getters ----------

    public String getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    // There is no getPassword() on purpose: other classes should use
    // validateCredentials(). (toCSV() still saves it to the file.)

    // ---------- Validated setters ----------

    public void setFullName(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("Full name cannot be empty.");
        }
        this.fullName = fullName.trim();
    }

    public void setEmail(String email) {
        if (email == null || !email.contains("@") || email.trim().length() < 3) {
            throw new IllegalArgumentException("Please enter a valid email.");
        }
        this.email = email.trim();
    }

    public void setPassword(String password) {
        if (password == null || password.length() < 4 || password.contains(",")) {
            throw new IllegalArgumentException("Password must be at least 4 characters, with no commas.");
        }
        this.password = password;
    }

    // ---------- Login check ----------

    /**
     * Returns true if the loginId (user ID or email) and the password match.
     * LoginFrame can call this directly.
     */
    public boolean validateCredentials(String loginId, String enteredPassword) {
        if (loginId == null || enteredPassword == null) {
            return false;
        }
        boolean idMatches = userId.equalsIgnoreCase(loginId.trim())
                || email.equalsIgnoreCase(loginId.trim());
        return idMatches && password.equals(enteredPassword);
    }

    // ---------- Saving to file ----------

    /**
     * One CSV line for FileStorageManager.
     * Format: Role,userId,fullName,email,password
     * Subclasses add their own extra values at the end.
     */
    public String toCSV() {
        return getRole() + ","
                + clean(userId) + ","
                + clean(fullName) + ","
                + clean(email) + ","
                + clean(password);
    }

    // Commas inside text would break the CSV, so replace them
    protected static String clean(String text) {
        return text.replace(",", ";").replace("\n", " ");
    }

    @Override
    public String toString() {
        return userId + " - " + fullName + " (" + getRole() + ")";
    }
}

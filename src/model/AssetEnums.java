package model;

/**
 * Shared enumeration constants for the Shaggar Institute of Technology
 * IT Asset Checkout System.
 *
 * Package: model
 * Group: Electrical Group 3 (CS 2010)
 */
public final class AssetEnums {

    // Prevent instantiation since this class only groups related enums
    private AssetEnums() {
    }

    /**
     * Tracks the checkout lifecycle of an IT asset.
     */
    public enum AssetStatus {
        AVAILABLE("Available"),
        ON_LOAN("On Loan"),
        UNDER_MAINTENANCE("Under Maintenance");

        private final String displayName;

        AssetStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        /**
         * Safely converts text (e.g., from a CSV file or UI input) into an AssetStatus.
         * Accepts either enum constant names ("ON_LOAN") or display labels ("On Loan").
         */
        public static AssetStatus fromString(String value) {
            if (value == null || value.trim().isEmpty()) {
                throw new IllegalArgumentException("Asset status cannot be empty.");
            }
            String normalized = value.trim().toUpperCase().replace(' ', '_');
            try {
                return AssetStatus.valueOf(normalized);
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Unknown asset status: " + value);
            }
        }

        @Override
        public String toString() {
            return displayName;
        }
    }

    /**
     * Tracks physical condition at inventory intake, checkout, and return.
     */
    public enum Condition {
        NEW("New", true),
        GOOD("Good", true),
        FAIR("Fair", true),
        DAMAGED("Damaged", false);

        private final String displayName;
        private final boolean borrowable;

        Condition(String displayName, boolean borrowable) {
            this.displayName = displayName;
            this.borrowable = borrowable;
        }

        public String getDisplayName() {
            return displayName;
        }

        /**
         * Returns false when an asset's condition should block checkout.
         */
        public boolean isBorrowable() {
            return borrowable;
        }

        public static Condition fromString(String value) {
            if (value == null || value.trim().isEmpty()) {
                throw new IllegalArgumentException("Condition cannot be empty.");
            }
            String normalized = value.trim().toUpperCase().replace(' ', '_');
            try {
                return Condition.valueOf(normalized);
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Unknown condition: " + value);
            }
        }

        @Override
        public String toString() {
            return displayName;
        }
    }

    /**
     * Distinguishes borrower categories for role-based checkout limits.
     */
    public enum BorrowerRole {
        STUDENT("Student", 2),
        STAFF("Staff", 5);

        private final String displayName;
        private final int defaultMaxItems;

        BorrowerRole(String displayName, int defaultMaxItems) {
            this.displayName = displayName;
            this.defaultMaxItems = defaultMaxItems;
        }

        public String getDisplayName() {
            return displayName;
        }

        public int getDefaultMaxItems() {
            return defaultMaxItems;
        }

        public static BorrowerRole fromString(String value) {
            if (value == null || value.trim().isEmpty()) {
                throw new IllegalArgumentException("Borrower role cannot be empty.");
            }
            String normalized = value.trim().toUpperCase().replace(' ', '_');
            try {
                return BorrowerRole.valueOf(normalized);
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Unknown borrower role: " + value);
            }
        }

        @Override
        public String toString() {
            return displayName;
        }
    }
}

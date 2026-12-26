package model;

import model.AssetEnums.AssetStatus;
import model.AssetEnums.Condition;

import java.util.Locale;

/**
 * Concrete Asset subclass representing a borrowable tablet at
 * Shaggar Institute of Technology (SIT).
 *
 * Package: model
 * Group: Electrical Group 3 (CS 2010)
 */
public class Tablet extends Asset {

    public static final String TYPE_TAG = "TABLET";
    public static final String CATEGORY = "Tablet";
    public static final int MAX_LOAN_DAYS = 5;

    private double screenSizeInches;
    private int storageGb;
    private boolean stylusIncluded;

    /**
     * Full constructor used when specifying an initial status or reloading from storage.
     */
    public Tablet(String assetId,
                  String name,
                  String location,
                  Condition condition,
                  AssetStatus status,
                  double screenSizeInches,
                  int storageGb,
                  boolean stylusIncluded) {
        super(assetId, name, CATEGORY, location, condition, status);
        this.screenSizeInches = validateScreenSize(screenSizeInches);
        this.storageGb = validateStorageGb(storageGb);
        this.stylusIncluded = stylusIncluded;
    }

    /**
     * Convenience constructor for registering a new tablet (defaults to AVAILABLE,
     * unless its condition is non-borrowable, in which case Asset sets UNDER_MAINTENANCE).
     */
    public Tablet(String assetId,
                  String name,
                  String location,
                  Condition condition,
                  double screenSizeInches,
                  int storageGb,
                  boolean stylusIncluded) {
        this(assetId, name, location, condition, AssetStatus.AVAILABLE,
                screenSizeInches, storageGb, stylusIncluded);
    }

    // -------------------------------------------------------------------------
    // Polymorphic overrides from Asset
    // -------------------------------------------------------------------------

    @Override
    public int getMaxLoanDays() {
        return MAX_LOAN_DAYS;
    }

    @Override
    public String getAssetDetails() {
        return String.format(
                Locale.US,
                "%s | %s | %.1f\" display | %d GB storage | Stylus: %s | Location: %s | Condition: %s | Status: %s | Max Loan: %d days",
                getAssetId(),
                getName(),
                screenSizeInches,
                storageGb,
                stylusIncluded ? "Included" : "Not Included",
                getLocation(),
                getCondition().getDisplayName(),
                getStatus().getDisplayName(),
                getMaxLoanDays()
        );
    }

    /**
     * Pipe-delimited format (10 fields):
     * TABLET|assetId|name|category|location|CONDITION|STATUS|screenSizeInches|storageGb|stylusIncluded
     */
    @Override
    public String toFileString() {
        return String.join(
                FIELD_DELIMITER,
                TYPE_TAG,
                toBaseFileString(),
                String.valueOf(screenSizeInches),
                String.valueOf(storageGb),
                String.valueOf(stylusIncluded)
        );
    }

    /**
     * Reconstructs a Tablet object from a split pipe-delimited line.
     */
    public static Tablet fromFileParts(String[] parts) {
        if (parts == null || parts.length != 10) {
            throw new IllegalArgumentException(
                    "Invalid Tablet record: expected 10 fields, found "
                            + (parts == null ? 0 : parts.length) + "."
            );
        }
        String assetId = parts[1];
        String name = parts[2];
        // parts[3] is category ("Tablet"), enforced by the constructor
        String location = parts[4];
        Condition condition = Condition.fromString(parts[5]);
        AssetStatus status = AssetStatus.fromString(parts[6]);

        double screenSizeInches;
        try {
            screenSizeInches = Double.parseDouble(parts[7].trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(
                    "Invalid screen size for tablet " + assetId + ": " + parts[7]
            );
        }

        int storageGb;
        try {
            storageGb = Integer.parseInt(parts[8].trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(
                    "Invalid storage value for tablet " + assetId + ": " + parts[8]
            );
        }

        boolean stylusIncluded = parseBooleanStrict(parts[9], assetId);

        return new Tablet(assetId, name, location, condition, status,
                screenSizeInches, storageGb, stylusIncluded);
    }

    // -------------------------------------------------------------------------
    // Getters and validated setters
    // -------------------------------------------------------------------------

    public double getScreenSizeInches() {
        return screenSizeInches;
    }

    public void setScreenSizeInches(double screenSizeInches) {
        this.screenSizeInches = validateScreenSize(screenSizeInches);
    }

    public int getStorageGb() {
        return storageGb;
    }

    public void setStorageGb(int storageGb) {
        this.storageGb = validateStorageGb(storageGb);
    }

    public boolean isStylusIncluded() {
        return stylusIncluded;
    }

    public void setStylusIncluded(boolean stylusIncluded) {
        this.stylusIncluded = stylusIncluded;
    }

    // -------------------------------------------------------------------------
    // Internal validation helpers
    // -------------------------------------------------------------------------

    private static double validateScreenSize(double screenSizeInches) {
        if (Double.isNaN(screenSizeInches) || Double.isInfinite(screenSizeInches)
                || screenSizeInches <= 0.0) {
            throw new IllegalArgumentException("Screen size must be a positive number of inches.");
        }
        return screenSizeInches;
    }

    private static int validateStorageGb(int storageGb) {
        if (storageGb <= 0) {
            throw new IllegalArgumentException("Storage must be greater than 0 GB.");
        }
        return storageGb;
    }

    private static boolean parseBooleanStrict(String raw, String assetId) {
        if (raw == null) {
            throw new IllegalArgumentException(
                    "Missing stylus flag for tablet " + assetId + "."
            );
        }
        String normalized = raw.trim().toLowerCase(Locale.US);
        if ("true".equals(normalized)) {
            return true;
        }
        if ("false".equals(normalized)) {
            return false;
        }
        throw new IllegalArgumentException(
                "Invalid stylus flag for tablet " + assetId + ": " + raw + " (expected true or false)."
        );
    }
}

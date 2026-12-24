package model;

import model.AssetEnums.AssetStatus;
import model.AssetEnums.Condition;

/**
 * Concrete Asset subclass representing a borrowable laptop at
 * Shaggar Institute of Technology (SIT).
 *
 * Package: model
 * Group: Electrical Group 3 (CS 2010)
 */
public class Laptop extends Asset {

    public static final String TYPE_TAG = "LAPTOP";
    public static final String CATEGORY = "Laptop";
    public static final int MAX_LOAN_DAYS = 7;

    private int ramGb;
    private String operatingSystem;
    private final String serialNumber;

    /**
     * Full constructor used when specifying an initial status or reloading from storage.
     */
    public Laptop(String assetId,
                  String name,
                  String location,
                  Condition condition,
                  AssetStatus status,
                  int ramGb,
                  String operatingSystem,
                  String serialNumber) {
        super(assetId, name, CATEGORY, location, condition, status);
        this.ramGb = validateRamGb(ramGb);
        this.operatingSystem = requireNonBlank(operatingSystem, "Operating system");
        this.serialNumber = requireNonBlank(serialNumber, "Serial number").toUpperCase();
    }

    /**
     * Convenience constructor for registering a new laptop (defaults to AVAILABLE,
     * unless its condition is non-borrowable, in which case Asset sets UNDER_MAINTENANCE).
     */
    public Laptop(String assetId,
                  String name,
                  String location,
                  Condition condition,
                  int ramGb,
                  String operatingSystem,
                  String serialNumber) {
        this(assetId, name, location, condition, AssetStatus.AVAILABLE,
                ramGb, operatingSystem, serialNumber);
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
                "%s | %s | %d GB RAM | OS: %s | S/N: %s | Location: %s | Condition: %s | Status: %s | Max Loan: %d days",
                getAssetId(),
                getName(),
                ramGb,
                operatingSystem,
                serialNumber,
                getLocation(),
                getCondition().getDisplayName(),
                getStatus().getDisplayName(),
                getMaxLoanDays()
        );
    }

    /**
     * Pipe-delimited format (10 fields):
     * LAPTOP|assetId|name|category|location|CONDITION|STATUS|ramGb|operatingSystem|serialNumber
     */
    @Override
    public String toFileString() {
        return String.join(
                FIELD_DELIMITER,
                TYPE_TAG,
                toBaseFileString(),
                String.valueOf(ramGb),
                cleanField(operatingSystem),
                cleanField(serialNumber)
        );
    }

    /**
     * Reconstructs a Laptop object from a split CSV/pipe-delimited line.
     */
    public static Laptop fromFileParts(String[] parts) {
        if (parts == null || parts.length != 10) {
            throw new IllegalArgumentException(
                    "Invalid Laptop record: expected 10 fields, found "
                            + (parts == null ? 0 : parts.length) + "."
            );
        }
        String assetId = parts[1];
        String name = parts[2];
        // parts[3] is category ("Laptop"), enforced by the constructor
        String location = parts[4];
        Condition condition = Condition.fromString(parts[5]);
        AssetStatus status = AssetStatus.fromString(parts[6]);

        int ramGb;
        try {
            ramGb = Integer.parseInt(parts[7].trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid RAM value for laptop " + assetId + ": " + parts[7]);
        }

        String operatingSystem = parts[8];
        String serialNumber = parts[9];

        return new Laptop(assetId, name, location, condition, status,
                ramGb, operatingSystem, serialNumber);
    }

    // -------------------------------------------------------------------------
    // Getters and validated setters
    // -------------------------------------------------------------------------

    public int getRamGb() {
        return ramGb;
    }

    public void setRamGb(int ramGb) {
        this.ramGb = validateRamGb(ramGb);
    }

    public String getOperatingSystem() {
        return operatingSystem;
    }

    public void setOperatingSystem(String operatingSystem) {
        this.operatingSystem = requireNonBlank(operatingSystem, "Operating system");
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    // -------------------------------------------------------------------------
    // Internal validation helper
    // -------------------------------------------------------------------------

    private static int validateRamGb(int ramGb) {
        if (ramGb <= 0) {
            throw new IllegalArgumentException("RAM must be greater than 0 GB.");
        }
        return ramGb;
    }
}

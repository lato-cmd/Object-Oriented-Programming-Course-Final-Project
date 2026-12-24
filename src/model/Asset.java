package model;

import model.AssetEnums.AssetStatus;
import model.AssetEnums.Condition;

import java.util.Objects;

/**
 * Abstract base class representing any borrowable IT asset at
 * Shaggar Institute of Technology (SIT).
 *
 * Concrete subclasses (Laptop, Projector, NetworkDevice) extend this class
 * to provide hardware-specific fields, loan durations, and serialization.
 *
 * Package: model
 * Group: Electrical Group 3 (CS 2010)
 */
public abstract class Asset {

    // Delimiter used when writing/reading records in data/assets.csv
    public static final String FIELD_DELIMITER = "|";

    private final String assetId;
    private String name;
    private final String category;
    private String location;
    private Condition condition;
    private AssetStatus status;

    /**
     * Protected constructor called by concrete subclasses via super(...).
     */
    protected Asset(String assetId,
                    String name,
                    String category,
                    String location,
                    Condition condition,
                    AssetStatus status) {
        this.assetId = requireNonBlank(assetId, "Asset ID").toUpperCase();
        this.name = requireNonBlank(name, "Asset name");
        this.category = requireNonBlank(category, "Category");
        this.location = requireNonBlank(location, "Location");
        this.condition = Objects.requireNonNull(condition, "Condition cannot be null.");
        AssetStatus initialStatus = Objects.requireNonNull(status, "Status cannot be null.");

        // Invariant: a non-borrowable (e.g., DAMAGED) asset cannot start as AVAILABLE
        if (!this.condition.isBorrowable() && initialStatus == AssetStatus.AVAILABLE) {
            this.status = AssetStatus.UNDER_MAINTENANCE;
        } else {
            this.status = initialStatus;
        }
    }

    // -------------------------------------------------------------------------
    // Abstract methods (polymorphic contract implemented by every subclass)
    // -------------------------------------------------------------------------

    /**
     * Returns the maximum number of days this asset type may be borrowed.
     */
    public abstract int getMaxLoanDays();

    /**
     * Returns a readable summary including subclass-specific technical specs.
     */
    public abstract String getAssetDetails();

    /**
     * Serializes this asset (including its type tag and subclass fields) into
     * one pipe-delimited line for FileStorageManager.
     *
     * Format prefix: TYPE|assetId|name|category|location|CONDITION|STATUS|...
     */
    public abstract String toFileString();

    // -------------------------------------------------------------------------
    // Controlled state-transition methods (encapsulation)
    // -------------------------------------------------------------------------

    /**
     * Returns true only when the asset is both AVAILABLE and in borrowable condition.
     */
    public boolean isAvailableForCheckout() {
        return status == AssetStatus.AVAILABLE && condition.isBorrowable();
    }

    /**
     * Transitions this asset from AVAILABLE to ON_LOAN.
     * CheckoutManager should verify business rules and throw AssetUnavailableException
     * before calling this; this check acts as a final object-integrity safeguard.
     */
    public void markAsCheckedOut() {
        if (!isAvailableForCheckout()) {
            throw new IllegalStateException(
                    "Asset " + assetId + " cannot be checked out (status=" + status
                            + ", condition=" + condition + ")."
            );
        }
        this.status = AssetStatus.ON_LOAN;
    }

    /**
     * Transitions this asset from ON_LOAN back to AVAILABLE (or UNDER_MAINTENANCE
     * if returned in a non-borrowable condition such as DAMAGED).
     */
    public void markAsReturned(Condition returnCondition) {
        if (this.status != AssetStatus.ON_LOAN) {
            throw new IllegalStateException(
                    "Asset " + assetId + " is not currently on loan."
            );
        }
        this.condition = Objects.requireNonNull(returnCondition, "Return condition cannot be null.");
        this.status = this.condition.isBorrowable()
                ? AssetStatus.AVAILABLE
                : AssetStatus.UNDER_MAINTENANCE;
    }

    /**
     * Moves an idle asset into maintenance. Prevents pulling an item while it is checked out.
     */
    public void markUnderMaintenance() {
        if (this.status == AssetStatus.ON_LOAN) {
            throw new IllegalStateException(
                    "Cannot send asset " + assetId + " to maintenance while it is on loan."
            );
        }
        this.status = AssetStatus.UNDER_MAINTENANCE;
    }

    /**
     * Returns an asset from maintenance back to AVAILABLE once its condition is borrowable.
     */
    public void markAvailable() {
        if (this.status == AssetStatus.ON_LOAN) {
            throw new IllegalStateException(
                    "Asset " + assetId + " must be returned before marking it available."
            );
        }
        if (!this.condition.isBorrowable()) {
            throw new IllegalStateException(
                    "Cannot mark asset " + assetId + " available while condition is "
                            + this.condition.getDisplayName() + "."
            );
        }
        this.status = AssetStatus.AVAILABLE;
    }

    // -------------------------------------------------------------------------
    // Getters and validated setters
    // -------------------------------------------------------------------------

    public String getAssetId() {
        return assetId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = requireNonBlank(name, "Asset name");
    }

    public String getCategory() {
        return category;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = requireNonBlank(location, "Location");
    }

    public Condition getCondition() {
        return condition;
    }

    public void setCondition(Condition condition) {
        this.condition = Objects.requireNonNull(condition, "Condition cannot be null.");
        // Automatically take damaged idle items out of circulation
        if (!this.condition.isBorrowable() && this.status == AssetStatus.AVAILABLE) {
            this.status = AssetStatus.UNDER_MAINTENANCE;
        }
    }

    public AssetStatus getStatus() {
        return status;
    }

    // -------------------------------------------------------------------------
    // Shared helpers for subclasses
    // -------------------------------------------------------------------------

    /**
     * Returns the common base columns in the exact order expected by FileStorageManager:
     * assetId|name|category|location|CONDITION|STATUS
     */
    protected String toBaseFileString() {
        return String.join(
                FIELD_DELIMITER,
                cleanField(assetId),
                cleanField(name),
                cleanField(category),
                cleanField(location),
                condition.name(),
                status.name()
        );
    }

    /**
     * Strips line breaks and delimiter characters so user text cannot corrupt saved rows.
     */
    protected static String cleanField(String value) {
        if (value == null) {
            return "";
        }
        return value.replace(FIELD_DELIMITER, "/")
                .replace("\r", " ")
                .replace("\n", " ")
                .trim();
    }

    protected static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be empty.");
        }
        return value.trim();
    }

    // -------------------------------------------------------------------------
    // Identity & display
    // -------------------------------------------------------------------------

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Asset)) {
            return false;
        }
        Asset other = (Asset) obj;
        return this.assetId.equalsIgnoreCase(other.assetId);
    }

    @Override
    public int hashCode() {
        return this.assetId.toUpperCase().hashCode();
    }

    @Override
    public String toString() {
        return assetId + " - " + name + " (" + status.getDisplayName() + ")";
    }
}

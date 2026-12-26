package model;

import model.AssetEnums.Condition;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Objects;

/**
 * Entity class linking a Borrower and an Asset for a single checkout-and-return
 * lifecycle in the Shaggar Institute of Technology (SIT) IT Asset Checkout System.
 *
 * Package: model
 * Group: Electrical Group 3 (CS 2010)
 */
public class LoanRecord {

    // Delimiter used when writing/reading records in data/loans.csv
    public static final String FIELD_DELIMITER = "|";

    private final String loanId;
    private final Borrower borrower;
    private final Asset asset;
    private final LocalDate checkoutDate;
    private final LocalDate dueDate;
    private LocalDate returnDate;                 // null while the loan is active
    private final Condition checkoutCondition;
    private Condition returnCondition;            // null while the loan is active
    private final boolean integrityPledgeAccepted;
    private String conditionNotes;

    /**
     * Convenience constructor for creating a brand-new active checkout.
     */
    public LoanRecord(String loanId,
                      Borrower borrower,
                      Asset asset,
                      LocalDate checkoutDate,
                      LocalDate dueDate,
                      Condition checkoutCondition,
                      boolean integrityPledgeAccepted,
                      String conditionNotes) {
        this(
                loanId,
                borrower,
                asset,
                checkoutDate,
                dueDate,
                null,
                checkoutCondition,
                null,
                integrityPledgeAccepted,
                conditionNotes
        );
    }

    /**
     * Full constructor used for both active checkouts and reloading closed/active
     * loan history records from storage.
     */
    public LoanRecord(String loanId,
                      Borrower borrower,
                      Asset asset,
                      LocalDate checkoutDate,
                      LocalDate dueDate,
                      LocalDate returnDate,
                      Condition checkoutCondition,
                      Condition returnCondition,
                      boolean integrityPledgeAccepted,
                      String conditionNotes) {
        this.loanId = requireNonBlank(loanId, "Loan ID").toUpperCase(Locale.US);
        this.borrower = Objects.requireNonNull(borrower, "Borrower cannot be null.");
        this.asset = Objects.requireNonNull(asset, "Asset cannot be null.");
        this.checkoutDate = Objects.requireNonNull(checkoutDate, "Checkout date cannot be null.");
        this.dueDate = Objects.requireNonNull(dueDate, "Due date cannot be null.");
        this.checkoutCondition = Objects.requireNonNull(checkoutCondition, "Checkout condition cannot be null.");
        this.integrityPledgeAccepted = integrityPledgeAccepted;
        this.conditionNotes = cleanField(conditionNotes);

        if (this.dueDate.isBefore(this.checkoutDate)) {
            throw new IllegalArgumentException(
                    "Due date (" + this.dueDate + ") cannot be before checkout date (" + this.checkoutDate + ")."
            );
        }

        // Invariant: returnDate and returnCondition must both be empty (active) or both populated (closed)
        if ((returnDate == null) != (returnCondition == null)) {
            throw new IllegalArgumentException(
                    "Return date and return condition must either both be set or both be null."
            );
        }
        if (returnDate != null && returnDate.isBefore(this.checkoutDate)) {
            throw new IllegalArgumentException(
                    "Return date (" + returnDate + ") cannot be before checkout date (" + this.checkoutDate + ")."
            );
        }

        this.returnDate = returnDate;
        this.returnCondition = returnCondition;
    }

    // -------------------------------------------------------------------------
    // Lifecycle transitions & reporting helpers
    // -------------------------------------------------------------------------

    public boolean isReturned() {
        return returnDate != null;
    }

    public boolean isActive() {
        return returnDate == null;
    }

    public boolean isOverdue() {
        return isOverdue(LocalDate.now());
    }

    public boolean isOverdue(LocalDate asOfDate) {
        Objects.requireNonNull(asOfDate, "Reference date cannot be null.");
        return isActive() && asOfDate.isAfter(dueDate);
    }

    /**
     * Returns how many days past due an active loan is (0 if returned or not yet overdue).
     */
    public long getDaysOverdue() {
        return getDaysOverdue(LocalDate.now());
    }

    public long getDaysOverdue(LocalDate asOfDate) {
        if (!isOverdue(asOfDate)) {
            return 0L;
        }
        return ChronoUnit.DAYS.between(dueDate, asOfDate);
    }

    /**
     * Returns true if this loan has been returned after its scheduled due date.
     */
    public boolean wasReturnedLate() {
        return isReturned() && returnDate.isAfter(dueDate);
    }

    /**
     * Returns how many days late a closed loan was returned (0 if active or on time).
     */
    public long getDaysLate() {
        if (!wasReturnedLate()) {
            return 0L;
        }
        return ChronoUnit.DAYS.between(dueDate, returnDate);
    }

    /**
     * Returns true if the asset came back in a non-borrowable condition (e.g., DAMAGED).
     */
    public boolean wasReturnedDamaged() {
        return returnCondition != null && !returnCondition.isBorrowable();
    }

    /**
     * Closes this loan record by recording its return date, condition, and optional notes.
     * CheckoutManager validates rules and throws InvalidReturnException before calling this;
     * these checks act as a final object-integrity safeguard.
     */
    public void markAsReturned(LocalDate returnDate, Condition returnCondition, String returnNote) {
        if (isReturned()) {
            throw new IllegalStateException("Loan " + loanId + " has already been returned.");
        }
        Objects.requireNonNull(returnDate, "Return date cannot be null.");
        Objects.requireNonNull(returnCondition, "Return condition cannot be null.");

        if (returnDate.isBefore(this.checkoutDate)) {
            throw new IllegalArgumentException(
                    "Return date (" + returnDate + ") cannot be before checkout date (" + this.checkoutDate + ")."
            );
        }

        this.returnDate = returnDate;
        this.returnCondition = returnCondition;

        String cleanedNote = cleanField(returnNote);
        if (!cleanedNote.isEmpty()) {
            if (this.conditionNotes.isEmpty()) {
                this.conditionNotes = "Return: " + cleanedNote;
            } else {
                this.conditionNotes = this.conditionNotes + " ; Return: " + cleanedNote;
            }
        }
    }

    public String getStatusLabel() {
        if (isReturned()) {
            return wasReturnedLate() ? "Returned Late" : "Returned";
        }
        return isOverdue() ? "Overdue" : "Active";
    }

    // -------------------------------------------------------------------------
    // Serialization & reconstruction for FileStorageManager
    // -------------------------------------------------------------------------

    /**
     * Pipe-delimited format (10 fields):
     * loanId|borrowerId|assetId|checkoutDate|dueDate|returnDate|CHECKOUT_COND|RETURN_COND|pledgeAccepted|conditionNotes
     *
     * Note: FileStorageManager must split lines with line.split("\\|", -1) so a
     * trailing empty conditionNotes field is preserved.
     */
    public String toFileString() {
        return String.join(
                FIELD_DELIMITER,
                cleanField(loanId),
                cleanField(borrower.getUserId()),
                cleanField(asset.getAssetId()),
                checkoutDate.toString(),
                dueDate.toString(),
                returnDate == null ? "" : returnDate.toString(),
                checkoutCondition.name(),
                returnCondition == null ? "" : returnCondition.name(),
                String.valueOf(integrityPledgeAccepted),
                cleanField(conditionNotes)
        );
    }

    /**
     * Reconstructs a LoanRecord from a split pipe-delimited line using the
     * already-loaded Borrower and Asset instances from memory.
     */
    public static LoanRecord fromFileParts(String[] parts, Borrower borrower, Asset asset) {
        if (parts == null || parts.length != 10) {
            throw new IllegalArgumentException(
                    "Invalid LoanRecord row: expected 10 fields, found "
                            + (parts == null ? 0 : parts.length) + "."
            );
        }
        Objects.requireNonNull(borrower, "Resolved borrower cannot be null.");
        Objects.requireNonNull(asset, "Resolved asset cannot be null.");

        String loanId = parts[0];
        String expectedBorrowerId = parts[1].trim();
        String expectedAssetId = parts[2].trim();

        if (!borrower.getUserId().equalsIgnoreCase(expectedBorrowerId)) {
            throw new IllegalArgumentException(
                    "Loan " + loanId + " borrower mismatch: expected " + expectedBorrowerId
                            + ", got " + borrower.getUserId() + "."
            );
        }
        if (!asset.getAssetId().equalsIgnoreCase(expectedAssetId)) {
            throw new IllegalArgumentException(
                    "Loan " + loanId + " asset mismatch: expected " + expectedAssetId
                            + ", got " + asset.getAssetId() + "."
            );
        }

        LocalDate checkoutDate = parseLocalDate(parts[3], "checkoutDate", loanId);
        LocalDate dueDate = parseLocalDate(parts[4], "dueDate", loanId);
        LocalDate returnDate = parts[5].trim().isEmpty()
                ? null
                : parseLocalDate(parts[5], "returnDate", loanId);

        Condition checkoutCondition = Condition.fromString(parts[6]);
        Condition returnCondition = parts[7].trim().isEmpty()
                ? null
                : Condition.fromString(parts[7]);

        boolean pledgeAccepted = parseBooleanStrict(parts[8], loanId);
        String conditionNotes = parts[9];

        return new LoanRecord(
                loanId,
                borrower,
                asset,
                checkoutDate,
                dueDate,
                returnDate,
                checkoutCondition,
                returnCondition,
                pledgeAccepted,
                conditionNotes
        );
    }

    // -------------------------------------------------------------------------
    // Getters and validated setters
    // -------------------------------------------------------------------------

    public String getLoanId() {
        return loanId;
    }

    public Borrower getBorrower() {
        return borrower;
    }

    public String getBorrowerId() {
        return borrower.getUserId();
    }

    public Asset getAsset() {
        return asset;
    }

    public String getAssetId() {
        return asset.getAssetId();
    }

    public LocalDate getCheckoutDate() {
        return checkoutDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public Condition getCheckoutCondition() {
        return checkoutCondition;
    }

    public Condition getReturnCondition() {
        return returnCondition;
    }

    public boolean isIntegrityPledgeAccepted() {
        return integrityPledgeAccepted;
    }

    public String getConditionNotes() {
        return conditionNotes;
    }

    public void setConditionNotes(String conditionNotes) {
        this.conditionNotes = cleanField(conditionNotes);
    }

    // -------------------------------------------------------------------------
    // Internal parsing & validation helpers
    // -------------------------------------------------------------------------

    private static LocalDate parseLocalDate(String raw, String fieldName, String loanId) {
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(
                    "Invalid " + fieldName + " for loan " + loanId + ": " + raw + " (expected YYYY-MM-DD)."
            );
        }
    }

    private static boolean parseBooleanStrict(String raw, String loanId) {
        if (raw == null) {
            throw new IllegalArgumentException("Missing pledge flag for loan " + loanId + ".");
        }
        String normalized = raw.trim().toLowerCase(Locale.US);
        if ("true".equals(normalized)) {
            return true;
        }
        if ("false".equals(normalized)) {
            return false;
        }
        throw new IllegalArgumentException(
                "Invalid pledge flag for loan " + loanId + ": " + raw + " (expected true or false)."
        );
    }

    private static String cleanField(String value) {
        if (value == null) {
            return "";
        }
        return value.replace(FIELD_DELIMITER, "/")
                .replace("\r", " ")
                .replace("\n", " ")
                .trim();
    }

    private static String requireNonBlank(String value, String fieldName) {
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
        if (!(obj instanceof LoanRecord)) {
            return false;
        }
        LoanRecord other = (LoanRecord) obj;
        return this.loanId.equalsIgnoreCase(other.loanId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.loanId.toUpperCase(Locale.US));
    }

    @Override
    public String toString() {
        return String.format(
                "%s | %s -> %s | Due: %s | Status: %s",
                loanId,
                borrower.getUserId(),
                asset.getAssetId(),
                dueDate,
                getStatusLabel()
        );
    }
}

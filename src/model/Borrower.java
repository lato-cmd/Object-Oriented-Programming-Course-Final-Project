package model;

import model.AssetEnums.BorrowerRole;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Concrete User subclass representing a student or staff borrower at
 * Shaggar Institute of Technology (SIT).
 *
 * Package: model
 * Group: Electrical Group 3 (CS 2010)
 */
public class Borrower extends User {

    public static final String TYPE_TAG = "BORROWER";

    private BorrowerRole borrowerRole;
    private String department;
    private final List<String> activeLoanIds;

    /**
     * Full constructor used for both new borrower registration and CSV reloading.
     */
    public Borrower(String userId,
                    String fullName,
                    String email,
                    String passwordHash,
                    BorrowerRole borrowerRole,
                    String department) {
        super(userId, fullName, email, passwordHash);
        this.borrowerRole = Objects.requireNonNull(borrowerRole, "Borrower role cannot be null.");
        this.department = requireNonBlank(department, "Department");
        this.activeLoanIds = new ArrayList<>();
    }

    // -------------------------------------------------------------------------
    // Polymorphic overrides from User
    // -------------------------------------------------------------------------

    @Override
    public int getMaxAllowedItems() {
        return borrowerRole.getDefaultMaxItems();
    }

    @Override
    public String getRoleDisplayName() {
        return borrowerRole.getDisplayName() + " Borrower";
    }

    /**
     * Pipe-delimited format (7 fields):
     * BORROWER|userId|fullName|email|passwordHash|BORROWER_ROLE|department
     *
     * Note: activeLoanIds are rebuilt from data/loans.csv during startup so
     * loan history remains the single source of truth.
     */
    @Override
    public String toFileString() {
        return String.join(
                FIELD_DELIMITER,
                TYPE_TAG,
                toBaseFileString(),
                borrowerRole.name(),
                cleanField(department)
        );
    }

    /**
     * Reconstructs a Borrower object from a split pipe-delimited line.
     */
    public static Borrower fromFileParts(String[] parts) {
        if (parts == null || parts.length != 7) {
            throw new IllegalArgumentException(
                    "Invalid Borrower record: expected 7 fields, found "
                            + (parts == null ? 0 : parts.length) + "."
            );
        }
        String userId = parts[1];
        String fullName = parts[2];
        String email = parts[3];
        String passwordHash = parts[4];
        BorrowerRole borrowerRole = BorrowerRole.fromString(parts[5]);
        String department = parts[6];

        return new Borrower(userId, fullName, email, passwordHash, borrowerRole, department);
    }

    // -------------------------------------------------------------------------
    // Active loan tracking & limit enforcement (encapsulation)
    // -------------------------------------------------------------------------

    /**
     * Returns an unmodifiable view of this borrower's active loan IDs so
     * outside code cannot bypass addActiveLoan / removeActiveLoan checks.
     */
    public List<String> getActiveLoanIds() {
        return Collections.unmodifiableList(activeLoanIds);
    }

    public int getActiveLoanCount() {
        return activeLoanIds.size();
    }

    public boolean hasReachedLoanLimit() {
        return activeLoanIds.size() >= getMaxAllowedItems();
    }

    public boolean canBorrowMore() {
        return !hasReachedLoanLimit();
    }

    public boolean hasActiveLoan(String loanId) {
        if (loanId == null || loanId.trim().isEmpty()) {
            return false;
        }
        return activeLoanIds.contains(loanId.trim().toUpperCase(Locale.US));
    }

    /**
     * Registers an active loan ID under this borrower.
     * CheckoutManager should validate rules and throw LoanLimitExceededException
     * first; these checks act as a final object-integrity safeguard.
     */
    public void addActiveLoan(String loanId) {
        String normalized = requireNonBlank(loanId, "Loan ID").toUpperCase(Locale.US);
        if (activeLoanIds.contains(normalized)) {
            throw new IllegalStateException(
                    "Loan " + normalized + " is already active for user " + getUserId() + "."
            );
        }
        if (hasReachedLoanLimit()) {
            throw new IllegalStateException(
                    "User " + getUserId() + " has already reached the limit of "
                            + getMaxAllowedItems() + " active loans."
            );
        }
        activeLoanIds.add(normalized);
    }

    /**
     * Removes a loan ID when the corresponding item is returned.
     * Returns true if the ID was present and removed, false otherwise.
     */
    public boolean removeActiveLoan(String loanId) {
        if (loanId == null || loanId.trim().isEmpty()) {
            return false;
        }
        return activeLoanIds.remove(loanId.trim().toUpperCase(Locale.US));
    }

    // -------------------------------------------------------------------------
    // Getters and validated setters
    // -------------------------------------------------------------------------

    public BorrowerRole getBorrowerRole() {
        return borrowerRole;
    }

    /**
     * Updates the borrower's role, blocking a downgrade that would leave them
     * holding more active loans than the new role allows.
     */
    public void setBorrowerRole(BorrowerRole borrowerRole) {
        BorrowerRole validated = Objects.requireNonNull(borrowerRole, "Borrower role cannot be null.");
        if (activeLoanIds.size() > validated.getDefaultMaxItems()) {
            throw new IllegalStateException(
                    "Cannot change role to " + validated.getDisplayName()
                            + " while " + activeLoanIds.size() + " active loans are open "
                            + "(limit is " + validated.getDefaultMaxItems() + ")."
            );
        }
        this.borrowerRole = validated;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = requireNonBlank(department, "Department");
    }
}

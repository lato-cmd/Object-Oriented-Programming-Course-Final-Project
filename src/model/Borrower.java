package model;

import exception.LoanLimitExceededException;
import java.util.ArrayList;
import java.util.List;

/**
 * A student or staff member who can borrow equipment.
 * Keeps track of the loans that are still active and enforces
 * the role-based item limit.
 */
public class Borrower extends User {

    private String borrowerType;   // "Student" or "Staff"
    private final List<LoanRecord> activeLoans = new ArrayList<>();

    public Borrower(String userId, String fullName, String email,
                    String password, String borrowerType) {
        super(userId, fullName, email, password);
        setBorrowerType(borrowerType);
    }

    public String getBorrowerType() {
        return borrowerType;
    }

    public void setBorrowerType(String borrowerType) {
        if (borrowerType == null) {
            throw new IllegalArgumentException("Borrower type cannot be empty.");
        }
        String type = borrowerType.trim();
        if (type.equalsIgnoreCase("Student")) {
            this.borrowerType = "Student";
        } else if (type.equalsIgnoreCase("Staff")) {
            this.borrowerType = "Staff";
        } else {
            throw new IllegalArgumentException("Borrower type must be Student or Staff.");
        }
    }

    @Override
    public String getRole() {
        return "Borrower";
    }

    // Polymorphism: students can borrow 2 items, staff can borrow 5
    @Override
    public int getMaxAllowedItems() {
        if (borrowerType.equals("Staff")) {
            return 5;
        }
        return 2;
    }

    // ---------- Active loans ----------

    public int getActiveLoanCount() {
        return activeLoans.size();
    }

    /** True if this borrower is still allowed to borrow one more item. */
    public boolean canBorrowMore() {
        return activeLoans.size() < getMaxAllowedItems();
    }

    /** A copy of the list, so other classes cannot change it by accident. */
    public List<LoanRecord> getActiveLoans() {
        return new ArrayList<>(activeLoans);
    }

    /** Adds a loan. Throws LoanLimitExceededException if the limit is reached. */
    public void addLoan(LoanRecord loan) throws LoanLimitExceededException {
        if (loan == null) {
            throw new IllegalArgumentException("Loan cannot be null.");
        }
        if (!canBorrowMore()) {
            throw new LoanLimitExceededException(getFullName() + " ("
                    + borrowerType + ") can only borrow "
                    + getMaxAllowedItems() + " items at a time.");
        }
        activeLoans.add(loan);
    }

    /** Used when loading saved loans, so no limit check. */
    public void restoreLoan(LoanRecord loan) {
        activeLoans.add(loan);
    }

    /** Removes a loan when the item is returned. Returns true if it was found. */
    public boolean removeLoan(LoanRecord loan) {
        return activeLoans.remove(loan);
    }

    // Base CSV + borrower type
    @Override
    public String toCSV() {
        return super.toCSV() + "," + borrowerType;
    }
}

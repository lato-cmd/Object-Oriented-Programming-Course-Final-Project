package exception;

/**
 * Thrown when a borrower attempts to check out more IT assets than
 * their role permits (e.g., 2 active loans for students, 5 for staff).
 *
 * Package: exception
 * Group: Electrical Group 3 (CS 2010)
 */
public class LoanLimitExceededException extends Exception {

    private static final long serialVersionUID = 1L;

    private final String userId;
    private final int currentLoanCount;
    private final int maxAllowedItems;

    /**
     * Basic constructor accepting a user-friendly error message.
     */
    public LoanLimitExceededException(String message) {
        this(null, -1, -1, message);
    }

    /**
     * Contextual constructor capturing the borrower ID, active loan count,
     * and maximum allowed items for their role.
     */
    public LoanLimitExceededException(String userId,
                                      int currentLoanCount,
                                      int maxAllowedItems,
                                      String message) {
        super(message);
        this.userId = userId;
        this.currentLoanCount = currentLoanCount;
        this.maxAllowedItems = maxAllowedItems;
    }

    /**
     * Constructor for wrapping an underlying cause if needed.
     */
    public LoanLimitExceededException(String message, Throwable cause) {
        super(message, cause);
        this.userId = null;
        this.currentLoanCount = -1;
        this.maxAllowedItems = -1;
    }

    public String getUserId() {
        return userId;
    }

    /**
     * Returns the borrower's active loan count at the time of rejection,
     * or -1 if unspecified.
     */
    public int getCurrentLoanCount() {
        return currentLoanCount;
    }

    /**
     * Returns the borrower's allowed active loan limit,
     * or -1 if unspecified.
     */
    public int getMaxAllowedItems() {
        return maxAllowedItems;
    }
}